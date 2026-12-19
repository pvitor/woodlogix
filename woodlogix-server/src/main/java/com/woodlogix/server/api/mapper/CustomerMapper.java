package com.woodlogix.server.api.mapper;

import com.woodlogix.application.customer.CustomerInput;
import com.woodlogix.application.customer.CustomerRow;
import com.woodlogix.application.customer.CustomerDeletionStatus;
import com.woodlogix.server.api.dto.CustomerRequest;
import com.woodlogix.server.api.dto.CustomerResponse;
import com.woodlogix.server.api.dto.CustomerDeletionStatusResponse;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

import java.util.List;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface CustomerMapper {
    CustomerInput toInput(CustomerRequest request);

    CustomerResponse toResponse(CustomerRow row);

    CustomerDeletionStatusResponse toDeletionStatusResponse(CustomerDeletionStatus status);

    List<CustomerResponse> toResponses(List<CustomerRow> rows);
}
