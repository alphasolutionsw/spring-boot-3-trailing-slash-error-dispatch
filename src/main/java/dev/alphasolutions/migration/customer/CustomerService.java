package dev.alphasolutions.migration.customer;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CustomerService {

    private final CustomerRepository repository;

    public CustomerService(CustomerRepository repository) {
        this.repository = repository;
    }

    public List<CustomerResponse> list(CustomerStatus status, String name) {
        CustomerStatus effective = status == null ? CustomerStatus.ACTIVE : status;
        return repository.search(effective, name == null ? "" : name).stream()
                .map(CustomerResponse::from)
                .toList();
    }

    public CustomerResponse get(Long id) {
        return repository.findById(id)
                .map(CustomerResponse::from)
                .orElseThrow(() -> new CustomerNotFoundException(id));
    }

    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        if (repository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateEmailException(request.email());
        }
        return CustomerResponse.from(repository.save(new Customer(request.name().trim(), request.email().trim())));
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new CustomerNotFoundException(id);
        }
        repository.deleteById(id);
    }
}
