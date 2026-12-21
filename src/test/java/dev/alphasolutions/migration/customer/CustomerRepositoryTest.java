package dev.alphasolutions.migration.customer;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class CustomerRepositoryTest {

    @Autowired
    CustomerRepository repository;

    @Test
    void searchFiltersByStatusAndNameIgnoringCase() {
        Customer ada = repository.save(new Customer("Ada Lovelace", "ada@example.com"));
        Customer grace = new Customer("Grace Hopper", "grace@example.com");
        grace.setStatus(CustomerStatus.SUSPENDED);
        repository.save(grace);

        List<Customer> active = repository.search(CustomerStatus.ACTIVE, "LOVE");
        List<Customer> suspended = repository.search(CustomerStatus.SUSPENDED, "");

        assertThat(active).extracting(Customer::getId).containsExactly(ada.getId());
        assertThat(suspended).extracting(Customer::getName).containsExactly("Grace Hopper");
    }

    @Test
    void emailLookupIsCaseInsensitive() {
        repository.save(new Customer("Ada Lovelace", "Ada@Example.com"));

        assertThat(repository.existsByEmailIgnoreCase("ada@example.COM")).isTrue();
        assertThat(repository.findByEmailIgnoreCase("ADA@EXAMPLE.COM")).isPresent();
    }
}
