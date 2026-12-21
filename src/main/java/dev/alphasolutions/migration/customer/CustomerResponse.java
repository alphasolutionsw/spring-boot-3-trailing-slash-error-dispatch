package dev.alphasolutions.migration.customer;

import java.time.Instant;

public record CustomerResponse(Long id, String name, String email, CustomerStatus status, Instant createdAt) {

    static CustomerResponse from(Customer c) {
        return new CustomerResponse(c.getId(), c.getName(), c.getEmail(), c.getStatus(), c.getCreatedAt());
    }
}
