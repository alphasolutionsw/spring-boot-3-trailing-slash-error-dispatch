package dev.alphasolutions.migration.customer;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    boolean existsByEmailIgnoreCase(String email);

    Optional<Customer> findByEmailIgnoreCase(String email);

    // Hibernate 6 parses JPQL/HQL with a stricter, ANTLR-based parser. Queries that
    // relied on sloppy syntax in Hibernate 5 (implicit joins, missing aliases,
    // positional "?" without an index) can fail at startup. This one is written the strict way.
    @Query("""
            select c
            from Customer c
            where c.status = :status
              and lower(c.name) like lower(concat('%', :namePart, '%'))
            order by c.createdAt desc
            """)
    List<Customer> search(@Param("status") CustomerStatus status, @Param("namePart") String namePart);
}
