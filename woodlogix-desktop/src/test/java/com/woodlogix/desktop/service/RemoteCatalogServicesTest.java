package com.woodlogix.desktop.service;

import com.woodlogix.desktop.api.client.EdgeBandingApiClient;
import com.woodlogix.desktop.api.client.HardwareApiClient;
import com.woodlogix.desktop.api.client.MaterialApiClient;
import com.woodlogix.desktop.api.dto.EdgeBandingRequest;
import com.woodlogix.desktop.api.dto.EdgeBandingResponse;
import com.woodlogix.desktop.api.dto.HardwareRequest;
import com.woodlogix.desktop.api.dto.HardwareResponse;
import com.woodlogix.desktop.api.dto.MaterialRequest;
import com.woodlogix.desktop.api.dto.MaterialResponse;
import com.woodlogix.desktop.api.mapper.EdgeBandingMapperImpl;
import com.woodlogix.desktop.api.mapper.HardwareMapperImpl;
import com.woodlogix.desktop.api.mapper.MaterialMapperImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RemoteCatalogServicesTest {
    @Test
    void delegatesMaterialOperationsAndPreservesReturnedRow() {
        MaterialApiClient client = mock(MaterialApiClient.class);
        RemoteMaterialService service =
                new RemoteMaterialService(client, new MaterialMapperImpl());
        MaterialData data = new MaterialData(
                "MDF", "White", new BigDecimal("18"),
                new BigDecimal("2750"), new BigDecimal("1840"),
                new BigDecimal("120.50"));
        MaterialRequest request = new MaterialRequest(
                "MDF", "White", new BigDecimal("18"),
                new BigDecimal("2750"), new BigDecimal("1840"),
                new BigDecimal("120.50"));
        MaterialResponse response = new MaterialResponse(
                "material-1", "MDF", "White", new BigDecimal("18"),
                new BigDecimal("2750"), new BigDecimal("1840"),
                new BigDecimal("120.50"));
        when(client.create(request)).thenReturn(response);
        when(client.update("material-1", request)).thenReturn(response);
        when(client.findAll()).thenReturn(List.of(response));

        assertEquals("material-1", service.create(data).id());
        assertEquals("material-1", service.update("material-1", data).id());
        assertEquals("material-1", service.findAll().get(0).id());
        service.delete("material-1");

        verify(client).create(request);
        verify(client).update("material-1", request);
        verify(client).findAll();
        verify(client).delete("material-1");
    }

    @Test
    void delegatesEdgeBandingOperationsAndPreservesReturnedRow() {
        EdgeBandingApiClient client = mock(EdgeBandingApiClient.class);
        RemoteEdgeBandingService service =
                new RemoteEdgeBandingService(client, new EdgeBandingMapperImpl());
        EdgeBandingData data = new EdgeBandingData(
                "PVC", new BigDecimal("22"), new BigDecimal("2.50"));
        EdgeBandingRequest request = new EdgeBandingRequest(
                "PVC", new BigDecimal("22"), new BigDecimal("2.50"));
        EdgeBandingResponse response = new EdgeBandingResponse(
                "edge-1", "PVC", new BigDecimal("22"), new BigDecimal("2.50"));
        when(client.create(request)).thenReturn(response);
        when(client.update("edge-1", request)).thenReturn(response);
        when(client.findAll()).thenReturn(List.of(response));

        assertEquals("edge-1", service.create(data).id());
        assertEquals("edge-1", service.update("edge-1", data).id());
        assertEquals("edge-1", service.findAll().get(0).id());
        service.delete("edge-1");

        verify(client).create(request);
        verify(client).update("edge-1", request);
        verify(client).findAll();
        verify(client).delete("edge-1");
    }

    @Test
    void delegatesHardwareOperationsAndPreservesReturnedRow() {
        HardwareApiClient client = mock(HardwareApiClient.class);
        RemoteHardwareService service =
                new RemoteHardwareService(client, new HardwareMapperImpl());
        HardwareData data = new HardwareData(
                "Hinge", "unit", new BigDecimal("12.34"));
        HardwareRequest request = new HardwareRequest(
                "Hinge", "unit", new BigDecimal("12.34"));
        HardwareResponse response = new HardwareResponse(
                "hardware-1", "Hinge", "unit", new BigDecimal("12.34"));
        when(client.create(request)).thenReturn(response);
        when(client.update("hardware-1", request)).thenReturn(response);
        when(client.findAll()).thenReturn(List.of(response));

        assertEquals("hardware-1", service.create(data).id());
        assertEquals("hardware-1", service.update("hardware-1", data).id());
        assertEquals("hardware-1", service.findAll().get(0).id());
        service.delete("hardware-1");

        verify(client).create(request);
        verify(client).update("hardware-1", request);
        verify(client).findAll();
        verify(client).delete("hardware-1");
    }

    @Test
    void preservesCatalogHttpConflictFailures() {
        MaterialApiClient materialClient = mock(MaterialApiClient.class);
        EdgeBandingApiClient edgeBandingClient = mock(EdgeBandingApiClient.class);
        HardwareApiClient hardwareClient = mock(HardwareApiClient.class);
        RemoteMaterialService materialService =
                new RemoteMaterialService(materialClient, new MaterialMapperImpl());
        RemoteEdgeBandingService edgeBandingService =
                new RemoteEdgeBandingService(edgeBandingClient, new EdgeBandingMapperImpl());
        RemoteHardwareService hardwareService =
                new RemoteHardwareService(hardwareClient, new HardwareMapperImpl());
        RuntimeException materialConflict = new RuntimeException("409 material conflict");
        RuntimeException edgeBandingConflict = new RuntimeException("409 edge conflict");
        RuntimeException hardwareConflict = new RuntimeException("409 hardware conflict");
        doThrow(materialConflict).when(materialClient).delete("material-1");
        doThrow(edgeBandingConflict).when(edgeBandingClient).delete("edge-1");
        doThrow(hardwareConflict).when(hardwareClient).delete("hardware-1");

        assertSame(materialConflict, assertThrows(RuntimeException.class,
                () -> materialService.delete("material-1")));
        assertSame(edgeBandingConflict, assertThrows(RuntimeException.class,
                () -> edgeBandingService.delete("edge-1")));
        assertSame(hardwareConflict, assertThrows(RuntimeException.class,
                () -> hardwareService.delete("hardware-1")));
    }
}
