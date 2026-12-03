package com.woodlogix.desktop.service;

import com.woodlogix.desktop.api.client.ProjectWorkpieceApiClient;
import com.woodlogix.desktop.api.dto.EdgeBandingResponse;
import com.woodlogix.desktop.api.dto.MaterialResponse;
import com.woodlogix.desktop.api.dto.ProjectWorkpieceRequest;
import com.woodlogix.desktop.api.dto.ProjectWorkpieceResponse;
import com.woodlogix.desktop.api.mapper.ProjectWorkpieceMapperImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RemoteProjectWorkpieceServiceTest {
    private final ProjectWorkpieceApiClient client =
            mock(ProjectWorkpieceApiClient.class);
    private final RemoteProjectWorkpieceService service =
            new RemoteProjectWorkpieceService(
                    client,
                    new ProjectWorkpieceMapperImpl());

    @Test
    void delegatesProjectWorkpieceGetCreateAndUpdateOperations() {
        MaterialResponse material = new MaterialResponse(
                "material-1", "MDF", "White", new BigDecimal("18"),
                new BigDecimal("2750"), new BigDecimal("1840"),
                new BigDecimal("120.50"));
        EdgeBandingResponse edge = new EdgeBandingResponse(
                "edge-1", "PVC", new BigDecimal("22"),
                new BigDecimal("2.50"));
        ProjectWorkpieceResponse response = new ProjectWorkpieceResponse(
                "piece-1", "project-1", "Counter", new BigDecimal("600"),
                new BigDecimal("400"), 2, material, edge,
                true, false, false, false);
        ProjectWorkpieceData data = new ProjectWorkpieceData(
                "project-1", "Counter", new BigDecimal("600"),
                new BigDecimal("400"), 2, "material-1", "edge-1",
                true, false, false, false);
        ProjectWorkpieceRequest request = new ProjectWorkpieceRequest(
                "project-1", "Counter", new BigDecimal("600"),
                new BigDecimal("400"), 2, "material-1", "edge-1",
                true, false, false, false);
        when(client.findByProject("project-1")).thenReturn(List.of(response));
        when(client.findAll()).thenReturn(List.of(response));
        when(client.create(request)).thenReturn(response);
        when(client.update("piece-1", request)).thenReturn(response);

        assertEquals("piece-1",
                service.findByProject("project-1").get(0).id());
        assertEquals("piece-1", service.findAll().get(0).id());
        assertEquals("piece-1", service.create(data).id());
        assertEquals("piece-1", service.update("piece-1", data).id());

        verify(client).findByProject("project-1");
        verify(client).findAll();
        verify(client).create(request);
        verify(client).update("piece-1", request);
    }

    @Test
    void preservesHttpAndTransportFailures() {
        RuntimeException failure = new RuntimeException("HTTP 409");
        when(client.findByProject("project-1")).thenThrow(failure);

        assertSame(failure, assertThrows(RuntimeException.class,
                () -> service.findByProject("project-1")));
    }
}
