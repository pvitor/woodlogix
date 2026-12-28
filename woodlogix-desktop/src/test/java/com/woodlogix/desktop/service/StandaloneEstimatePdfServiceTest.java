package com.woodlogix.desktop.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.woodlogix.core.model.MaterialPricePendingException;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StandaloneEstimatePdfServiceTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void exportsCompleteSnapshotWithoutPersistenceDependency() throws Exception {
        StandaloneEstimatePdfService service =
                new StandaloneEstimatePdfService(Locale.US);
        StandaloneEstimatePdfSnapshot snapshot = snapshot();
        Path destination = temporaryDirectory.resolve("standalone.pdf");

        service.export(snapshot, destination);

        assertTrue(Files.exists(destination));
        try (var document = Loader.loadPDF(destination.toFile())) {
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("STANDALONE ESTIMATE"));
            assertTrue(text.contains("Test customer"));
            assertTrue(text.contains("Valid until"));
            assertTrue(text.contains("Side panel"));
            assertTrue(text.contains("MDF"));
            assertTrue(text.contains("Hinge"));
            assertTrue(text.contains("Suggested price"));
        }
        snapshot = null;
        assertTrue(Files.exists(destination));
    }

    @Test
    void rendersLocalizedPortugueseDocumentAndCalculatedValues() throws Exception {
        StandaloneEstimatePdfService service =
                new StandaloneEstimatePdfService(Locale.forLanguageTag("pt-BR"));
        Path destination = temporaryDirectory.resolve("orcamento.pdf");

        service.export(snapshot(), destination);

        try (var document = Loader.loadPDF(destination.toFile())) {
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("ORÇAMENTO AVULSO"));
            assertTrue(text.contains("PEÇAS"));
            assertTrue(text.contains("FERRAGENS"));
            assertTrue(text.contains("Preço sugerido"));
            assertTrue(text.contains("R$"));
        }
    }

    @Test
    void refusesPdfWhenMaterialPriceIsPending() {
        StandaloneEstimatePdfService service =
                new StandaloneEstimatePdfService(Locale.US);
        StandaloneEstimatePdfSnapshot original = snapshot();
        StandaloneEstimatePdfSnapshot.Line line = original.lines().get(0);
        StandaloneEstimatePdfSnapshot pendingSnapshot = new StandaloneEstimatePdfSnapshot(
                original.customerName(),
                original.wasteFactor(),
                original.estimatedHours(),
                original.hourlyRate(),
                original.machineRate(),
                original.profitMargin(),
                original.expiresOn(),
                List.of(new StandaloneEstimatePdfSnapshot.Line(
                        line.name(),
                        line.lengthMm(),
                        line.widthMm(),
                        line.quantity(),
                        line.materialId(),
                        line.materialName(),
                        line.materialColor(),
                        line.materialThicknessMm(),
                        line.sheetLengthMm(),
                        line.sheetWidthMm(),
                        BigDecimal.ZERO,
                        line.edgeBandingId(),
                        line.edgeBandingName(),
                        line.edgeBandingWidthMm(),
                        line.edgeBandingPricePerMeter(),
                        line.edgeTop(),
                        line.edgeBottom(),
                        line.edgeLeft(),
                        line.edgeRight())),
                original.hardwares());
        Path destination = temporaryDirectory.resolve("pending-material.pdf");

        assertThrows(MaterialPricePendingException.class,
                () -> service.export(pendingSnapshot, destination));
        assertTrue(Files.notExists(destination));
    }

    @Test
    void propagatesFileWriteFailures() {
        StandaloneEstimatePdfService service =
                new StandaloneEstimatePdfService(Locale.US);
        Path directoryDestination = temporaryDirectory.resolve("existing-directory");
        assertTrue(directoryDestination.toFile().mkdir());

        assertThrows(java.io.IOException.class,
                () -> service.export(snapshot(), directoryDestination));
    }

    @Test
    void localizedBundlesContainStandaloneNavigationAndServerErrors() {
        for (Locale locale : List.of(
                Locale.forLanguageTag("pt-BR"), Locale.US,
                Locale.forLanguageTag("es-ES"))) {
            ResourceBundle messages = ResourceBundle.getBundle(
                    "com.woodlogix.desktop.i18n.messages", locale);
            assertTrue(messages.containsKey("nav.standalone-estimate"));
            assertTrue(messages.containsKey(
                    "error.standalone-estimate-expired"));
        }
    }

    private static StandaloneEstimatePdfSnapshot snapshot() {
        return new StandaloneEstimatePdfSnapshot(
                "Test customer",
                new BigDecimal("15"),
                new BigDecimal("5"),
                new BigDecimal("40"),
                new BigDecimal("10"),
                new BigDecimal("30"),
                LocalDate.of(2027, 1, 2),
                List.of(new StandaloneEstimatePdfSnapshot.Line(
                        "Side panel",
                        new BigDecimal("600"),
                        new BigDecimal("400"),
                        2,
                        "material-1", "MDF", "White",
                        new BigDecimal("15"), new BigDecimal("2750"),
                        new BigDecimal("1830"), new BigDecimal("350"),
                        "edge-1", "PVC White", new BigDecimal("22"),
                        new BigDecimal("4.50"), true, false, false, false)),
                List.of(new StandaloneEstimatePdfSnapshot.Hardware(
                        "hardware-1", "Hinge", "PAIR",
                        new BigDecimal("18"), 2)));
    }
}
