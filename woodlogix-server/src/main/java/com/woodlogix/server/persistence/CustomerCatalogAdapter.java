package com.woodlogix.server.persistence;

import com.woodlogix.application.customer.CustomerCatalogPort;
import com.woodlogix.application.customer.CustomerInUseException;
import com.woodlogix.application.customer.CustomerInput;
import com.woodlogix.application.customer.CustomerRow;
import com.woodlogix.application.customer.CustomerDeletionStatus;
import com.woodlogix.server.persistence.entity.CustomerEntity;
import com.woodlogix.server.persistence.repository.CustomerRepository;
import com.woodlogix.server.persistence.repository.ProjectEnvironmentRepository;
import com.woodlogix.server.persistence.repository.SalesProjectRepository;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class CustomerCatalogAdapter implements CustomerCatalogPort {
    private final CustomerRepository customers;
    private final ProjectEnvironmentRepository environments;
    private final SalesProjectRepository salesProjects;

    public CustomerCatalogAdapter(
            CustomerRepository customers,
            ProjectEnvironmentRepository environments,
            SalesProjectRepository salesProjects
    ) {
        this.customers = customers;
        this.environments = environments;
        this.salesProjects = salesProjects;
    }

    @Override
    public CustomerRow create(CustomerInput input) {
        return toRow(customers.saveAndFlush(new CustomerEntity(
                input.fullName(), input.phone(), input.email(), input.address())));
    }

    @Override
    public Optional<CustomerRow> update(String id, CustomerInput input) {
        return customers.findById(id).map(entity -> {
            entity.update(input.fullName(), input.phone(), input.email(), input.address());
            return toRow(customers.saveAndFlush(entity));
        });
    }

    @Override
    public List<CustomerRow> findAll() {
        return customers.findAll().stream().map(CustomerCatalogAdapter::toRow).toList();
    }

    @Override
    public List<CustomerRow> searchByAnyField(String term) {
        return customers
                .findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrPhoneContainingIgnoreCase(
                        term, term, term)
                .stream().map(CustomerCatalogAdapter::toRow).toList();
    }

    @Override
    public List<CustomerRow> searchByName(String name) {
        return customers.findByFullNameContainingIgnoreCase(name).stream()
                .map(CustomerCatalogAdapter::toRow).toList();
    }

    @Override
    public boolean exists(String id) {
        return customers.existsById(id);
    }

    @Override
    public CustomerDeletionStatus findDeletionStatus(String id) {
        return new CustomerDeletionStatus(
                environments.existsByCustomerId(id),
                salesProjects.existsByCustomerId(id));
    }
    @Override
    public void deleteAndFlush(String id) {
        try {
            customers.deleteById(id);
            customers.flush();
        } catch (DataAccessException exception) {
            if (!SqliteIntegrityErrors.isForeignKeyViolation(exception)) {
                throw exception;
            }
            throw new CustomerInUseException(exception);
        }
    }

    private static CustomerRow toRow(CustomerEntity customer) {
        return new CustomerRow(customer.getId(), customer.getFullName(), customer.getPhone(),
                customer.getEmail(), customer.getAddress());
    }
}
