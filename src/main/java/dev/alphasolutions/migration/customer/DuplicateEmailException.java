package dev.alphasolutions.migration.customer;

public class DuplicateEmailException extends RuntimeException {

    public DuplicateEmailException(String email) {
        super("A customer with email " + email + " already exists");
    }
}
