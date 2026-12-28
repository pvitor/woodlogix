package com.woodlogix.desktop.service;

import com.woodlogix.core.model.EdgeBanding;
import com.woodlogix.core.model.Hardware;
import com.woodlogix.core.model.HardwareUsage;
import com.woodlogix.core.model.Material;
import com.woodlogix.core.model.Workpiece;
import com.woodlogix.core.model.MaterialPricePendingException;
import com.woodlogix.core.service.PricingEngine;
import com.woodlogix.desktop.config.ConfigLoader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.UUID;

@Service
public class StandaloneEstimatePdfService {
    private static final Logger LOGGER =
            LoggerFactory.getLogger(StandaloneEstimatePdfService.class);
    private static final float LEFT_MARGIN = 48;
    private static final float TOP_POSITION = 756;
    private static final float BOTTOM_MARGIN = 54;
    private static final float LINE_SPACING = 18;

    private final Locale locale;
    private final ResourceBundle messages;
    private final PricingEngine pricingEngine = new PricingEngine();

    @Autowired
    public StandaloneEstimatePdfService() {
        this(Locale.forLanguageTag(ConfigLoader.load()
                .getProperty("woodlogix.ui.locale", "pt-BR")));
    }

    StandaloneEstimatePdfService(Locale locale) {
        this.locale = Objects.requireNonNull(locale, "locale must not be null");
        if (locale.getLanguage().isBlank()) {
            throw new IllegalArgumentException("woodlogix.ui.locale must be valid");
        }
        messages = ResourceBundle.getBundle(
                "com.woodlogix.desktop.i18n.messages",
                locale,
                ResourceBundle.Control.getNoFallbackControl(
                        ResourceBundle.Control.FORMAT_DEFAULT));
    }

    public void export(
            StandaloneEstimatePdfSnapshot snapshot,
            Path destination
    ) throws IOException {
        Objects.requireNonNull(snapshot, "snapshot must not be null");
        Objects.requireNonNull(destination, "destination must not be null");
        Calculation calculation = calculate(snapshot);
        Path absolutePath = destination.toAbsolutePath().normalize();
        Path parent = absolutePath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        try (PDDocument document = new PDDocument()) {
            try (PdfWriter writer = new PdfWriter(document)) {
            writer.write(text("standalone.pdf.title"), 18, true);
            writer.write("WoodLogix | " + formatDate(LocalDate.now()), 10, false);
            writer.space();
            if (hasText(snapshot.customerName())) {
                writer.write(text("standalone.pdf.customer"), 12, true);
                writer.write(snapshot.customerName(), 10, false);
            }
            writer.write(text("standalone.pdf.valid-until") + ": "
                    + formatDate(snapshot.expiresOn()), 10, false);

            writer.space();
            writer.write(text("standalone.pdf.pieces"), 12, true);
            if (snapshot.lines().isEmpty()) {
                writer.write(text("standalone.pdf.no-pieces"), 10, false);
            } else {
                for (StandaloneEstimatePdfSnapshot.Line line : snapshot.lines()) {
                    writer.write("- " + lineDescription(line), 10, false);
                    writer.write("  " + materialDescription(line), 9, false);
                    if (hasSelectedEdges(line)) {
                        writer.write("  " + edgeDescription(line), 9, false);
                    }
                }
            }

            writer.space();
            writer.write(text("standalone.pdf.hardware"), 12, true);
            if (snapshot.hardwares().isEmpty()) {
                writer.write(text("standalone.pdf.no-hardware"), 10, false);
            } else {
                for (StandaloneEstimatePdfSnapshot.Hardware hardware : snapshot.hardwares()) {
                    writer.write("- " + hardware.name() + " x " + hardware.quantity()
                            + " (" + hardware.unit() + ")", 10, false);
                }
            }

            writer.space();
            writer.write(text("standalone.pdf.values"), 12, true);
            writer.write(text("standalone.pdf.sheets") + ": "
                    + calculation.sheetCount(), 10, false);
            writer.write(text("pricing.material-cost") + ": "
                    + currency(calculation.materialCost()), 10, false);
            writer.write(text("pricing.edgebanding-cost") + ": "
                    + currency(calculation.edgeCost()), 10, false);
            writer.write(text("pricing.hardware-cost") + ": "
                    + currency(calculation.hardwareCost()), 10, false);
            writer.write(text("pricing.labor-cost") + ": "
                    + currency(calculation.laborCost()), 10, false);
            writer.write(text("pricing.base-cost") + ": "
                    + currency(calculation.baseCost()), 11, true);
            writer.write(text("standalone.pdf.suggested-price") + ": "
                    + currency(calculation.suggestedPrice()), 14, true);
            writer.space();
            writer.write(text("standalone.pdf.disclaimer"), 8, false);
            }
            document.save(absolutePath.toFile());
        }
        LOGGER.info("Standalone estimate PDF exported");
    }

    private Calculation calculate(StandaloneEstimatePdfSnapshot snapshot) {
        List<Workpiece> workpieces = snapshot.lines().stream()
                .map(this::toCore)
                .toList();
        List<HardwareUsage> hardwareUsages = snapshot.hardwares().stream()
                .map(hardware -> new HardwareUsage(
                        new Hardware(hardware.hardwareId(), hardware.name(),
                                hardware.unit(), hardware.unitPrice().doubleValue()),
                        hardware.quantity()))
                .toList();
        double waste = snapshot.wasteFactor().doubleValue();
        double hours = snapshot.estimatedHours().doubleValue();
        double hourlyRate = snapshot.hourlyRate().doubleValue();
        double machineRate = snapshot.machineRate().doubleValue();
        double margin = snapshot.profitMargin().doubleValue();
        long sheets = pricingEngine.calculateSheetCount(workpieces, waste);
        double materialCost = pricingEngine.calculateSheetConsumption(workpieces, waste);
        double edgeCost = pricingEngine.calculateEdgeBandingCost(workpieces);
        double hardwareCost = hardwareUsages.stream()
                .mapToDouble(usage -> usage.getHardware().getUnitPrice()
                        * usage.getQuantity())
                .sum();
        double laborCost = hours * (hourlyRate + machineRate);
        double baseCost = pricingEngine.calculateBaseProjectCost(
                workpieces, hardwareUsages, hours, hourlyRate, machineRate, waste);
        double suggested = pricingEngine.calculateTotalProjectCost(
                workpieces, hardwareUsages, hours, hourlyRate, machineRate, margin, waste);
        return new Calculation(sheets, materialCost, edgeCost, hardwareCost,
                laborCost, baseCost, suggested);
    }

    private Workpiece toCore(StandaloneEstimatePdfSnapshot.Line line) {
        Material material = new Material(
                line.materialId(), line.materialName(), line.materialColor(),
                line.materialThicknessMm().doubleValue(),
                line.sheetLengthMm().doubleValue(),
                line.sheetWidthMm().doubleValue(),
                line.pricePerSheet().doubleValue());
        EdgeBanding edgeBanding = line.edgeBandingId() == null
                ? null
                : new EdgeBanding(
                        line.edgeBandingId(), line.edgeBandingName(),
                        line.edgeBandingWidthMm().doubleValue(),
                        line.edgeBandingPricePerMeter().doubleValue());
        return new Workpiece(
                UUID.randomUUID().toString(), line.name(),
                line.lengthMm().doubleValue(), line.widthMm().doubleValue(),
                line.quantity(), material, edgeBanding,
                line.edgeTop(), line.edgeBottom(), line.edgeLeft(), line.edgeRight());
    }

    private String lineDescription(StandaloneEstimatePdfSnapshot.Line line) {
        return line.name() + " - " + decimal(line.lengthMm()) + " x "
                + decimal(line.widthMm()) + " mm, " + text("pricing.quantity")
                + ": " + line.quantity();
    }

    private String materialDescription(StandaloneEstimatePdfSnapshot.Line line) {
        return text("pricing.material") + ": " + line.materialName()
                + " (" + line.materialColor() + ", "
                + decimal(line.materialThicknessMm()) + " mm)";
    }

    private String edgeDescription(StandaloneEstimatePdfSnapshot.Line line) {
        List<String> edges = new ArrayList<>();
        if (line.edgeTop()) edges.add(text("edge.top"));
        if (line.edgeBottom()) edges.add(text("edge.bottom"));
        if (line.edgeLeft()) edges.add(text("edge.left"));
        if (line.edgeRight()) edges.add(text("edge.right"));
        return text("pricing.edgebanding") + ": " + line.edgeBandingName()
                + " (" + String.join(", ", edges) + ")";
    }

    private static boolean hasSelectedEdges(StandaloneEstimatePdfSnapshot.Line line) {
        return line.edgeTop() || line.edgeBottom() || line.edgeLeft()
                || line.edgeRight();
    }

    private String currency(double amount) {
        return NumberFormat.getCurrencyInstance(locale).format(amount);
    }

    private String formatDate(LocalDate date) {
        return date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                .withLocale(locale));
    }

    private String text(String key) {
        return messages.getString(key);
    }

    private static String decimal(java.math.BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private record Calculation(
            long sheetCount,
            double materialCost,
            double edgeCost,
            double hardwareCost,
            double laborCost,
            double baseCost,
            double suggestedPrice
    ) {
    }

    private static final class PdfWriter implements AutoCloseable {
        private final PDDocument document;
        private PDPageContentStream content;
        private float y = TOP_POSITION;

        private PdfWriter(PDDocument document) throws IOException {
            this.document = document;
            newPage();
        }

        private void write(String text, int fontSize, boolean bold) throws IOException {
            for (String line : wrap(text, 90)) {
                if (y < BOTTOM_MARGIN) {
                    newPage();
                }
                content.beginText();
                content.setFont(new PDType1Font(bold
                        ? Standard14Fonts.FontName.HELVETICA_BOLD
                        : Standard14Fonts.FontName.HELVETICA), fontSize);
                content.newLineAtOffset(LEFT_MARGIN, y);
                content.showText(line);
                content.endText();
                y -= LINE_SPACING;
            }
        }

        private void space() {
            y -= LINE_SPACING / 2;
        }

        private static List<String> wrap(String text, int maximum) {
            List<String> lines = new ArrayList<>();
            String remaining = text == null ? "" : text;
            while (remaining.length() > maximum) {
                int split = remaining.lastIndexOf(' ', maximum);
                if (split < maximum / 2) {
                    split = maximum;
                }
                lines.add(remaining.substring(0, split));
                remaining = remaining.substring(split).stripLeading();
            }
            lines.add(remaining);
            return lines;
        }

        private void newPage() throws IOException {
            if (content != null) {
                content.close();
            }
            PDPage page = new PDPage();
            document.addPage(page);
            content = new PDPageContentStream(document, page);
            y = TOP_POSITION;
        }

        @Override
        public void close() throws IOException {
            if (content != null) {
                content.close();
            }
        }
    }
}
