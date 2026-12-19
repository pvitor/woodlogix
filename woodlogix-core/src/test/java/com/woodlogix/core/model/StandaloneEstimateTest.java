package com.woodlogix.core.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StandaloneEstimateTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 18);

    @Test
    void rejectsInvalidEstimateAndLineIds() {
        assertThrows(NullPointerException.class,
                () -> new StandaloneEstimateId(null));
        assertThrows(IllegalArgumentException.class,
                () -> new StandaloneEstimateId(" "));
        assertThrows(NullPointerException.class,
                () -> new StandaloneEstimateLineId(null));
        assertThrows(IllegalArgumentException.class,
                () -> new StandaloneEstimateLineId(""));
    }

    @Test
    void rejectsInvalidCalculationParameters() {
        assertInvalidParameter(new BigDecimal("-1"), BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE);
        assertInvalidParameter(BigDecimal.ZERO, new BigDecimal("-1"), BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE);
        assertInvalidParameter(BigDecimal.ZERO, BigDecimal.ONE, new BigDecimal("-1"), BigDecimal.ONE, BigDecimal.ONE);
        assertInvalidParameter(BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ONE, new BigDecimal("-1"), BigDecimal.ONE);
        assertInvalidParameter(BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, new BigDecimal("-1"));
        assertInvalidParameter(BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, new BigDecimal("100"));
    }

    @Test
    void rejectsInvalidLinesAndTapeRequirement() {
        assertThrows(NullPointerException.class,
                () -> validLineWith("line", null, BigDecimal.ONE, 1, "material"));
        assertThrows(IllegalArgumentException.class,
                () -> validLineWith("line", "Part", BigDecimal.ZERO, 1, "material"));
        assertThrows(IllegalArgumentException.class,
                () -> validLineWith("line", "Part", BigDecimal.ONE, 0, "material"));
        assertThrows(IllegalArgumentException.class,
                () -> validLineWith("line", "Part", BigDecimal.ONE, 1, " "));
        assertThrows(IllegalArgumentException.class, () -> new StandaloneEstimateLine(
                new StandaloneEstimateLineId("line"), "Part",
                BigDecimal.ONE, BigDecimal.ONE, 1, "material", null,
                true, false, false, false));
        assertThrows(IllegalArgumentException.class, () -> new StandaloneEstimateLine(
                new StandaloneEstimateLineId("line"), " ", 
                BigDecimal.ONE, BigDecimal.ONE, 1, "material", null,
                false, false, false, false));
    }

    @Test
    void rejectsInvalidHardwareQuantityAndHardwareId() {
        assertThrows(NullPointerException.class,
                () -> new StandaloneEstimateHardware(null, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new StandaloneEstimateHardware(" ", 1));
        assertThrows(IllegalArgumentException.class,
                () -> new StandaloneEstimateHardware("hardware", 0));
    }

    @Test
    void createsAndRestoresEstimateAndKeepsListsImmutable() {
        StandaloneEstimateLine line = validLine("line");
        StandaloneEstimateHardware hardware = new StandaloneEstimateHardware("hardware", 2);

        StandaloneEstimate created = StandaloneEstimate.create(
                new StandaloneEstimateId("estimate-1"),
                "Customer",
                BigDecimal.ZERO, new BigDecimal("8"), new BigDecimal("100"),
                new BigDecimal("50"), new BigDecimal("20"),
                TODAY.plusDays(15), List.of(line), List.of(hardware));
        StandaloneEstimate restored = StandaloneEstimate.restore(
                created.getEstimateId(), created.getCustomerName(), created.getWasteFactor(),
                created.getEstimatedHours(), created.getHourlyRate(), created.getMachineRate(),
                created.getProfitMargin(), created.getExpiresOn(),
                created.getLines(), created.getHardwares());

        assertEquals(created.getEstimateId(), restored.getEstimateId());
        assertEquals(created.getLines(), restored.getLines());
        assertEquals(created.getHardwares(), restored.getHardwares());
        assertThrows(UnsupportedOperationException.class,
                () -> created.getLines().add(validLine("other")));
        assertThrows(UnsupportedOperationException.class,
                () -> created.getHardwares().clear());
    }

    @Test
    void sourceListsAreCopiedAndNullOptionalCustomerIsPreserved() {
        List<StandaloneEstimateLine> lines = new ArrayList<>();
        lines.add(validLine("line"));
        StandaloneEstimate estimate = StandaloneEstimate.create(
                null, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, TODAY.plusDays(15),
                lines, new ArrayList<>());
        lines.clear();

        assertNull(estimate.getCustomerName());
        assertEquals(1, estimate.getLines().size());
        assertThrows(IllegalArgumentException.class,
                () -> StandaloneEstimate.create(
                        " ", BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                        BigDecimal.ZERO, BigDecimal.ZERO, TODAY,
                        List.of(), List.of()));
    }

    @Test
    void lineOperationsPreserveOrderAndRejectDuplicateIds() {
        StandaloneEstimate estimate = validEstimate();
        StandaloneEstimate withA = estimate.addLine(validLine("a"));
        StandaloneEstimate withAB = withA.addLine(validLine("b"));

        assertEquals(List.of("line", "line-2", "a", "b"),
                withAB.getLines().stream()
                        .map(line -> line.getLineId().getValue())
                        .toList());
        assertThrows(IllegalArgumentException.class,
                () -> withAB.addLine(validLine("a")));

        StandaloneEstimate replaced = withAB.replaceLine(validLine("b"));
        assertEquals("b", replaced.getLines().get(replaced.getLines().size() - 1)
                .getLineId().getValue());
        assertThrows(IllegalArgumentException.class,
                () -> estimate.replaceLine(validLine("missing")));

        StandaloneEstimate removed = replaced.removeLine(
                new StandaloneEstimateLineId("a"));
        assertEquals(List.of("line", "line-2", "b"), removed.getLines().stream()
                .map(line -> line.getLineId().getValue()).toList());
        assertThrows(IllegalArgumentException.class, () ->
                removed.removeLine(new StandaloneEstimateLineId("missing")));
    }

    @Test
    void duplicateLineIdsAreRejectedDuringConstruction() {
        assertThrows(IllegalArgumentException.class, () -> new StandaloneEstimate(
                new StandaloneEstimateId("estimate"),
                null,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, TODAY,
                List.of(validLine("duplicate"), validLine("duplicate")),
                List.of()));
    }

    @Test
    void contentComparisonIncludesCustomerParametersLinesAndHardwaresNotExpiry() {
        StandaloneEstimate first = validEstimate();
        StandaloneEstimate sameContentDifferentExpiry = StandaloneEstimate.restore(
                first.getEstimateId(), first.getCustomerName(), first.getWasteFactor(),
                first.getEstimatedHours(), first.getHourlyRate(), first.getMachineRate(),
                first.getProfitMargin(), TODAY.plusDays(30),
                first.getLines(), first.getHardwares());

        assertFalse(first.hasRealChange(sameContentDifferentExpiry));

        StandaloneEstimate changedCustomer = first.replaceContent(
                "Another", first.getWasteFactor(), first.getEstimatedHours(),
                first.getHourlyRate(), first.getMachineRate(), first.getProfitMargin(),
                first.getLines(), first.getHardwares());
        assertTrue(first.hasRealChange(changedCustomer));

        StandaloneEstimate reordered = first.replaceHardwares(List.of(
                new StandaloneEstimateHardware("hardware-b", 1),
                new StandaloneEstimateHardware("hardware-a", 2)));
        StandaloneEstimate reverse = reordered.replaceHardwares(List.of(
                new StandaloneEstimateHardware("hardware-a", 2),
                new StandaloneEstimateHardware("hardware-b", 1)));
        assertFalse(reordered.hasRealChange(reverse));
    }

    @Test
    void replacingOnlyExpiryDoesNotCreateRealContentChange() {
        StandaloneEstimate estimate = validEstimate();
        StandaloneEstimate renewed = estimate.replaceExpiresOn(TODAY.plusDays(30));

        assertNotSame(estimate, renewed);
        assertFalse(estimate.hasRealChange(renewed));
        assertFalse(estimate.isExpired(TODAY));
        assertFalse(renewed.isExpired(TODAY.plusDays(30)));
        assertTrue(renewed.isExpired(TODAY.plusDays(31)));
    }

    @Test
    void validityIsSuggestedFromTodayAndValidThroughoutExpiryDay() {
        assertEquals(TODAY.plusDays(15), StandaloneEstimate.suggestedExpiresOn(TODAY));
        StandaloneEstimate estimate = validEstimate();

        assertFalse(estimate.isExpired(TODAY));
        assertFalse(estimate.isExpired(TODAY.plusDays(15)));
        assertTrue(estimate.isExpired(TODAY.plusDays(16)));
    }

    @Test
    void replacingContentReturnsSameInstanceWithoutRealChange() {
        StandaloneEstimate estimate = validEstimate();
        StandaloneEstimate unchanged = estimate.replaceContent(
                estimate.getCustomerName(), estimate.getWasteFactor(),
                estimate.getEstimatedHours(), estimate.getHourlyRate(),
                estimate.getMachineRate(), estimate.getProfitMargin(),
                estimate.getLines(), estimate.getHardwares());

        assertEquals(estimate, unchanged);
    }

    private static void assertInvalidParameter(
            int waste, int hours, int hourly, int machine, int margin) {
        assertInvalidParameter(
                BigDecimal.valueOf(waste), BigDecimal.valueOf(hours),
                BigDecimal.valueOf(hourly), BigDecimal.valueOf(machine),
                BigDecimal.valueOf(margin));
    }

    private static void assertInvalidParameter(
            BigDecimal waste, BigDecimal hours, BigDecimal hourly,
            BigDecimal machine, BigDecimal margin) {
        assertThrows(RuntimeException.class, () -> StandaloneEstimate.create(
                new StandaloneEstimateId("estimate"),
                null, waste, hours, hourly, machine, margin,
                TODAY.plusDays(15), List.of(), List.of()));
    }

    private static StandaloneEstimateLine validLine(String id) {
        return validLineWith(id, "Part", BigDecimal.ONE, 1, "material");
    }

    private static StandaloneEstimateLine validLineWith(
            String id, String name, BigDecimal length, int quantity, String materialId) {
        return new StandaloneEstimateLine(
                new StandaloneEstimateLineId(id),
                name, length, new BigDecimal("200"), quantity,
                materialId, null, false, false, false, false);
    }

    private static StandaloneEstimate validEstimate() {
        return StandaloneEstimate.create(
                new StandaloneEstimateId("estimate"),
                "Customer",
                new BigDecimal("10"), new BigDecimal("8"),
                new BigDecimal("100"), new BigDecimal("50"),
                new BigDecimal("20"), TODAY.plusDays(15),
                List.of(validLine("line"),
                        validLine("line-2")),
                List.of(
                        new StandaloneEstimateHardware("hardware-a", 2),
                        new StandaloneEstimateHardware("hardware-b", 1)));
    }
}
