package dev.alphasolutions.migration.customer;

// Boot 2.7: import javax.validation.constraints.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Java 11 had a verbose class with getters/setters here. On Java 17+ a record does the job.
 */
public record CustomerRequest(
        @NotBlank(message = "name is required")
        @Size(max = 120, message = "name must be at most 120 characters")
        String name,

        @NotBlank(message = "email is required")
        @Email(message = "email must be a valid address")
        @Size(max = 200, message = "email must be at most 200 characters")
        String email) {
}
