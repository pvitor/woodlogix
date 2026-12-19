package com.woodlogix.desktop.api.mapper;

import com.woodlogix.desktop.api.dto.StandaloneEstimateResponse;
import com.woodlogix.desktop.service.StandaloneEstimateData;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class StandaloneEstimateMapperTest {
    private final StandaloneEstimateMapper mapper =
            new StandaloneEstimateMapperImpl();

    @Test
    void preservesLineIdsOrderDatesAndDecimalPrecision() {
        BigDecimal precise = new BigDecimal("123.4500000000000000001");
        LocalDate expiresOn = LocalDate.of(2027, 2, 28);
        StandaloneEstimateResponse response = new StandaloneEstimateResponse(
                "estimate-1",
                "Customer",
                precise,
                new BigDecimal("2.50"),
                new BigDecimal("45.00"),
                new BigDecimal("10.00"),
                new BigDecimal("30.00"),
                expiresOn,
                List.of(
                        line("line-b", "Panel B"),
                        line("line-a", "Panel A")),
                List.of(
                        new StandaloneEstimateResponse.HardwareResponse("hardware-b", 2),
                        new StandaloneEstimateResponse.HardwareResponse("hardware-a", 1)));

        StandaloneEstimateData data = mapper.toData(response);

        assertEquals("estimate-1", data.id());
        assertEquals(expiresOn, data.expiresOn());
        assertSame(precise, data.wasteFactor());
        assertEquals(List.of("line-b", "line-a"),
                data.lines().stream().map(StandaloneEstimateData.LineData::id).toList());
        assertEquals(List.of("hardware-b", "hardware-a"),
                data.hardwares().stream()
                        .map(StandaloneEstimateData.HardwareData::hardwareId)
                        .toList());
        assertEquals(List.of("line-b", "line-a"),
                mapper.toRequest(data).lines().stream()
                        .map(request -> request.id())
                        .toList());
        assertEquals(expiresOn, mapper.toRequest(data).expiresOn());
        assertSame(precise, mapper.toRequest(data).wasteFactor());
    }

    @Test
    void preservesEstimateOrderInCollections() {
        StandaloneEstimateResponse first = response("estimate-b");
        StandaloneEstimateResponse second = response("estimate-a");

        assertEquals(List.of("estimate-b", "estimate-a"),
                mapper.toData(List.of(first, second)).stream()
                        .map(StandaloneEstimateData::id)
                        .toList());
    }

    @Test
    void preservesExpiryDateWithoutApplyingLocalValidityFiltering() {
        LocalDate today = LocalDate.of(2026, 12, 18);
        StandaloneEstimateResponse response = new StandaloneEstimateResponse(
                "estimate-today", "Customer", BigDecimal.TEN, BigDecimal.ONE,
                BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO, today,
                List.of(), List.of());

        StandaloneEstimateData data = mapper.toData(response);

        assertEquals(today, data.expiresOn());
        assertEquals(today, mapper.toRequest(data).expiresOn());
    }

    private static StandaloneEstimateResponse.LineResponse line(
            String id,
            String name
    ) {
        return new StandaloneEstimateResponse.LineResponse(
                id, name, new BigDecimal("600.00"), new BigDecimal("400.00"),
                1, "material-1", null, false, false, false, false);
    }

    private static StandaloneEstimateResponse response(String id) {
        return new StandaloneEstimateResponse(
                id, "Customer", BigDecimal.TEN, BigDecimal.ONE, BigDecimal.ONE,
                BigDecimal.ZERO, BigDecimal.ZERO, LocalDate.of(2027, 1, 1),
                List.of(), List.of());
    }
}
