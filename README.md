# Spring Boot 3 upgrade broke your URLs: trailing slashes, 404s and 403/401 on /error

Code for the article [Spring Boot 3 Upgrade Broke Your URLs: Trailing Slashes, 404s and 403 on /error](https://dev.to/alphasolutionsw/spring-boot-3-upgrade-broke-your-urls-trailing-slashes-404s-and-403-on-error-22id).

The upgrade compiles and the app starts, then a client that has called `/api/customers/` for years starts getting 404s, and a public endpoint that used to return a normal error body now answers 401 or 403 with nothing in it. Neither shows up at compile time, because both are default behaviour changes in Spring Framework 6 and Spring Security 6.

This repo contains:

- `boot27-baseline/`: Spring Boot **2.7.18**, the "before" side.
- `boot3-probe/`: Spring Boot **3.3.13** with Spring Security **6.3.10**, the same minimal setup, with switches for the fixes.
- `src/`: the migrated customer service (REST + JPA + Spring Security, Boot 3.3.13 / Java 21) with `ProblemDetail` errors, plus `UrlCompatibilityTest`.

The "before" side of the article ran on Java 17 and the "after" side on Java 21. The HTTP responses quoted below are copied from real `curl` runs against the packaged apps.

## Symptom 1: a trailing slash turns into 404

On Boot 2.7, both of these returned 200:

```bash
curl -u user:user-demo-pass http://localhost:8080/api/customers
curl -u user:user-demo-pass http://localhost:8080/api/customers/
```

After the upgrade, the second returns:

```http
HTTP/1.1 404
Content-Type: application/problem+json

{"type":"about:blank","title":"Not Found","status":404,"detail":"No static resource api/customers.","instance":"/api/customers/"}
```

Spring MVC 5 treated a trailing slash as optional. Spring Framework 6 turned that off by default, so the request falls through to the static resource handler, and the "No static resource" message sends people looking in the wrong place.

In an app where nothing resolves that 404 inside MVC, it goes to `/error`, and the same trailing-slash request came back as **403 with an empty body** for a logged-in user and **401** for an anonymous one (see symptom 2).

### Fixes

1. **Fix the callers**, if you control them. Cleanest, keeps the new default.
2. **Map both paths** on the endpoints old clients call:
   ```java
   @GetMapping({"", "/"})
   public List<CustomerResponse> list(...) { ... }
   ```
   `GET /api/customers/` returned 200 again. Side effect: `POST /api/customers/` then returned **405** instead of 404, so add `"/"` to the `@PostMapping` too if clients POST there.
3. **Turn the old matching back on globally** (`boot3-probe/src/main/java/demo/TrailingSlashConfig.java`, enabled with `probe.trailing-slash=true`):
   ```java
   configurer.setUseTrailingSlashMatch(true); // deprecated since Spring Framework 6.0
   ```
   `/api/customers/` and `/api/customers/1/` went back to 200. Fine as a short-term bridge only.

## Symptom 2: error responses become 401 or 403 with an empty body

Spring Security 5 did not apply authorization rules to the container's ERROR dispatch by default. Spring Security 6 applies them to every dispatch type, ERROR included. If `/error` isn't permitted, the caller gets the security response instead of the error.

A public endpoint throwing `ResponseStatusException(NOT_FOUND)`, with `/public/**` set to `permitAll()`:

| Caller | Boot 2.7.18 | Boot 3.3.13, no rule for `/error` | Boot 3.3.13, ERROR dispatch permitted |
|---|---|---|---|
| anonymous `GET /public/missing` | 404 + JSON body | **401**, empty body | 404 + JSON body |
| `ROLE_USER` caller, `/error` under `anyRequest().hasRole("ADMIN")` | 404 + JSON body | **403**, empty body | 404 + JSON body |

To confirm it in the logs, set `logging.level.org.springframework.security=DEBUG` and look for a second `Securing GET /error` line after the original request was already allowed through.

### Fix

Permit the ERROR dispatch, and only the ERROR dispatch, as the first rule:

```java
auth.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
    .requestMatchers("/public/**").permitAll()
    ...
```

In `boot3-probe`, this is switched on with `probe.permit-error=true`. The migrated service uses `.requestMatchers("/error").permitAll()`, which fixes the error responses the same way, but also makes a direct anonymous `GET /error` reachable. The dispatcher rule opens only what the container needs.

Not every error goes through `/error`. When a `@RestControllerAdvice` handles the exception, the response is written directly, which is why the migrated service's `ProblemDetail` 404s never hit this.

## Why MockMvc can miss it

MockMvc doesn't run a real servlet container, so it never performs the ERROR dispatch. `boot3-probe/src/test/java/demo/ErrorDispatchTest.java` shows the 404 coming back with an empty body, and replays the ERROR dispatch by hand so the security rules for `/error` are actually exercised. Always check error bodies with `curl` against the running jar as well.

## Running it

Maven plus JDK 21 for the migrated service, JDK 17 or 21 for the two probe modules.

```bash
# migrated service: 13 tests, including UrlCompatibilityTest
mvn test

# Boot 3.3.13 probe: 2 tests
cd boot3-probe && mvn test && cd ..

# Boot 2.7.18 baseline (no tests, build and run it)
cd boot27-baseline && mvn package && cd ..
```

Run the probe on a real port and compare:

```bash
cd boot3-probe
mvn spring-boot:run
curl -i http://localhost:8080/public/missing                       # 401, empty body
mvn spring-boot:run -Dspring-boot.run.arguments=--probe.permit-error=true
curl -i http://localhost:8080/public/missing                       # 404 + JSON
```

```bash
mvn spring-boot:run   # migrated service on 8080
curl -i -u user:user-demo-pass http://localhost:8080/api/customers/   # 404 "No static resource"
```

## Checklist after a Boot 3 upgrade

- Call every public and client-facing endpoint with and without a trailing slash, using each HTTP method the clients use.
- Treat a 404 that says "No static resource" as a possible trailing-slash mismatch.
- Call a public endpoint that fails (bad input, missing record, forced error) without credentials and check that the status and body are the real error, not 401.
- If you see `Securing GET /error` in the debug log, add `dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()`.
- Don't rely on MockMvc alone for error responses.

The full worked migration is at [spring-boot-2-to-3-migration](https://github.com/alphasolutionsw/spring-boot-2-to-3-migration). If your Java 8 or 11 app needs upgrading to 17 or 21 and Spring Boot 3, Alpha Solutions does that on Fiverr: https://www.fiverr.com/alphasolutionsw/upgrade-your-java-app-to-17-or-21-and-spring-boot-3
