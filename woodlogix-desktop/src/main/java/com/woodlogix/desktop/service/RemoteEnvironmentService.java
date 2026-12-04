package com.woodlogix.desktop.service;

import com.woodlogix.application.environment.EnvironmentRow;
import com.woodlogix.core.enums.RoomType;
import com.woodlogix.desktop.api.client.EnvironmentApiClient;
import com.woodlogix.desktop.api.dto.EnvironmentResponse;
import com.woodlogix.desktop.api.mapper.EnvironmentMapper;
import com.woodlogix.desktop.service.event.EnvironmentChangedEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.Objects;

@Service
@Validated
public class RemoteEnvironmentService {
    private final EnvironmentApiClient client;
    private final EnvironmentMapper mapper;
    private final ApplicationEventPublisher eventPublisher;

    public RemoteEnvironmentService(
            EnvironmentApiClient client,
            EnvironmentMapper mapper,
            ApplicationEventPublisher eventPublisher
    ) {
        this.client = Objects.requireNonNull(client, "client must not be null");
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
        this.eventPublisher = Objects.requireNonNull(
                eventPublisher, "eventPublisher must not be null");
    }

    public List<EnvironmentRow> findAll() {
        return mapper.toRows(client.findAll());
    }

    public List<EnvironmentRow> findByCustomer(String customerId) {
        return mapper.toRows(client.findByCustomer(customerId));
    }

    public List<EnvironmentRow> createForCustomer(
            String customerId,
            List<RoomType> roomTypes,
            String customRoomType
    ) {
        List<EnvironmentResponse> response = client.createForCustomer(
                customerId, mapper.toAddRequest(roomTypes, customRoomType));
        eventPublisher.publishEvent(new EnvironmentChangedEvent());
        return mapper.toRows(response);
    }

    public List<EnvironmentRow> replaceCustomerEnvironments(
            String customerId,
            List<String> roomTypes
    ) {
        List<EnvironmentResponse> response = client.replaceCustomerEnvironments(
                customerId, mapper.toReplaceRequest(roomTypes));
        eventPublisher.publishEvent(new EnvironmentChangedEvent());
        return mapper.toRows(response);
    }

    public void delete(String environmentId) {
        client.delete(environmentId);
        eventPublisher.publishEvent(new EnvironmentChangedEvent());
    }

    public void deleteAllByCustomer(String customerId) {
        client.deleteAllByCustomer(customerId);
        eventPublisher.publishEvent(new EnvironmentChangedEvent());
    }
}
