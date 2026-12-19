package com.woodlogix.desktop.service;

import com.woodlogix.desktop.api.client.StandaloneEstimateApiClient;
import com.woodlogix.desktop.api.dto.StandaloneEstimateRequest;
import com.woodlogix.desktop.api.dto.StandaloneEstimateResponse;
import com.woodlogix.desktop.api.mapper.StandaloneEstimateMapperImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RemoteStandaloneEstimateServiceTest {
    private final StandaloneEstimateApiClient client =
            mock(StandaloneEstimateApiClient.class);
    private final StandaloneEstimateMapperImpl mapper =
            new StandaloneEstimateMapperImpl();
    private final RemoteStandaloneEstimateService service =
            new RemoteStandaloneEstimateService(client, mapper);

    @Test
    void delegatesAllOperationsAndMapsResponses() {
        StandaloneEstimateData data = data();
        StandaloneEstimateRequest request = mapper.toRequest(data);
        StandaloneEstimateResponse response = response();
        when(client.create(request)).thenReturn(response);
        when(client.findAllValid()).thenReturn(List.of(response));
        when(client.findById("estimate-1")).thenReturn(response);
        when(client.update("estimate-1", request)).thenReturn(response);

        assertEquals("estimate-1", service.create(data).id());
        assertEquals("estimate-1", service.findAllValid().get(0).id());
        assertEquals(List.of("line-b", "line-a"),
                service.findById("estimate-1").lines().stream()
                        .map(StandaloneEstimateData.LineData::id)
                        .toList());
        assertEquals("estimate-1",
                service.update("estimate-1", data).id());
        service.delete("estimate-1");

        verify(client).create(request);
        verify(client).findAllValid();
        verify(client).findById("estimate-1");
        verify(client).update("estimate-1", request);
        verify(client).delete("estimate-1");
    }

    @Test
    void preservesClientFailures() {
        RuntimeException failure = new RuntimeException("HTTP failure");
        when(client.findById("estimate-1")).thenThrow(failure);

        assertSame(failure, assertThrows(RuntimeException.class,
                () -> service.findById("estimate-1")));
    }

    private static StandaloneEstimateData data() {
        return new StandaloneEstimateData(
                null, "Customer", new BigDecimal("15.00"), new BigDecimal("2.00"),
                new BigDecimal("30.00"), new BigDecimal("5.00"),
                new BigDecimal("25.00"), LocalDate.of(2027, 1, 15),
                List.of(
                        new StandaloneEstimateData.LineData(
                                "line-b", "Panel B", new BigDecimal("600.00"),
                                new BigDecimal("400.00"), 2, "material-1",
                                null, false, false, false, false),
                        new StandaloneEstimateData.LineData(
                                "line-a", "Panel A", new BigDecimal("300.00"),
                                new BigDecimal("200.00"), 1, "material-2",
                                null, false, false, false, false)),
                List.of(new StandaloneEstimateData.HardwareData("hardware-1", 2)));
    }

    private static StandaloneEstimateResponse response() {
        StandaloneEstimateData data = data();
        return toResponse(dataWithId(data));
    }

    private static StandaloneEstimateResponse toResponse(StandaloneEstimateData data) {
        return new StandaloneEstimateResponse(
                data.id(), data.customerName(), data.wasteFactor(),
                data.estimatedHours(), data.hourlyRate(), data.machineRate(),
                data.profitMargin(), data.expiresOn(),
                data.lines().stream()
                        .map(line -> new StandaloneEstimateResponse.LineResponse(
                                line.id(), line.name(), line.lengthMm(), line.widthMm(),
                                line.quantity(), line.materialId(), line.edgeBandingId(),
                                line.edgeTop(), line.edgeBottom(), line.edgeLeft(),
                                line.edgeRight()))
                        .toList(),
                data.hardwares().stream()
                        .map(hardware -> new StandaloneEstimateResponse.HardwareResponse(
                                hardware.hardwareId(), hardware.quantity()))
                        .toList());
    }

    private static StandaloneEstimateData dataWithId(StandaloneEstimateData data) {
        return new StandaloneEstimateData(
                "estimate-1", data.customerName(), data.wasteFactor(),
                data.estimatedHours(), data.hourlyRate(), data.machineRate(),
                data.profitMargin(), data.expiresOn(), data.lines(), data.hardwares());
    }
}
