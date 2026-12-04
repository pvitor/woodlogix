package com.woodlogix.desktop.service;

import com.woodlogix.application.customer.CustomerCatalog;
import com.woodlogix.application.customer.CustomerRow;
import com.woodlogix.application.environment.EnvironmentCatalog;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EnvironmentAndSalesPipelineServiceTest {
    @Test
    void environmentFacadeDelegatesCustomerQueriesToCustomerCatalog() {
        CustomerCatalog customers = mock(CustomerCatalog.class);
        EnvironmentService service = new EnvironmentService(mock(EnvironmentCatalog.class), customers);
        List<CustomerRow> allCustomers = List.of(
                new CustomerRow("1", "Ana", null, null, null),
                new CustomerRow("2", "Bruno", null, null, null)
        );
        List<CustomerRow> matchingCustomers = List.of(allCustomers.get(0));
        when(customers.findAll()).thenReturn(allCustomers);
        when(customers.findByName("  ana ")).thenReturn(matchingCustomers);

        assertSame(allCustomers, service.findCustomers());
        assertSame(matchingCustomers, service.findCustomers("  ana "));

        verify(customers).findAll();
        verify(customers).findByName("  ana ");
    }

}
