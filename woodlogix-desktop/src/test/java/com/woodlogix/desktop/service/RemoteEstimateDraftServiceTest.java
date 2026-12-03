package com.woodlogix.desktop.service;

import com.woodlogix.desktop.api.client.EstimateDraftApiClient;
import com.woodlogix.desktop.api.dto.ActiveDraftResponse;
import com.woodlogix.desktop.api.dto.EstimateDraftDto;
import com.woodlogix.desktop.api.mapper.EstimateDraftMapperImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RemoteEstimateDraftServiceTest {
    private final EstimateDraftApiClient client =
            mock(EstimateDraftApiClient.class);
    private final RemoteEstimateDraftService service =
            new RemoteEstimateDraftService(
                    client,
                    new EstimateDraftMapperImpl());

    @Test
    void delegatesGetAndPutAndMapsDraftData() {
        EstimateDraftData data = new EstimateDraftData(
                "project-1",
                new BigDecimal("15"),
                new BigDecimal("2"),
                new BigDecimal("30"),
                new BigDecimal("5"),
                new BigDecimal("25"),
                List.of(new EstimateDraftData.EstimateDraftWorkpieceData(
                        "piece-1", "Panel", new BigDecimal("100"),
                        new BigDecimal("200"), 2, "material-1", "edge-1",
                        true, false, false, false)),
                List.of(new EstimateDraftData.EstimateDraftHardwareData(
                        "hardware-1", 3)));
        EstimateDraftMapperImpl mapper = new EstimateDraftMapperImpl();
        EstimateDraftDto request = mapper.toRequest(data);
        ActiveDraftResponse response =
                new ActiveDraftResponse(mapperToResponse(data));
        when(client.findActiveDraft()).thenReturn(response);
        when(client.saveActiveDraft(request)).thenReturn(response);

        service.saveActiveDraft(data);

        assertEquals("project-1",
                service.findActiveDraft().orElseThrow().projectId());
        assertEquals("panel".toLowerCase(),
                service.findActiveDraft().orElseThrow()
                        .workpieces().get(0).name().toLowerCase());
        verify(client).saveActiveDraft(request);
        verify(client).findActiveDraft();
    }

    @Test
    void mapsNoDraftAndPreservesHttpFailure() {
        when(client.findActiveDraft()).thenReturn(
                new ActiveDraftResponse(null));
        assertEquals(java.util.Optional.empty(),
                service.findActiveDraft());

        RuntimeException failure = new RuntimeException("HTTP 409");
        when(client.findActiveDraft()).thenThrow(failure);
        assertSame(failure, assertThrows(RuntimeException.class,
                () -> service.findActiveDraft()));
    }

    private EstimateDraftDto mapperToResponse(EstimateDraftData data) {
        return new EstimateDraftMapperImpl().toRequest(data);
    }
}
