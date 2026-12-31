package com.woodlogix.core.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FurnitureFootGeometryTest {
    private final FurnitureFootSpecification footSpecification =
            new FurnitureFootSpecification(
                    new BigDecimal("50"),
                    new BigDecimal("50"),
                    new BigDecimal("100"),
                    new BigDecimal("50"));
    private final FurnitureBlockSpecification blockSpecification =
            new FurnitureBlockSpecification(
                    new BigDecimal("82"),
                    new BigDecimal("50"),
                    new BigDecimal("36"));

    @Test
    void rejectsIncompleteCornerSet() {
        FurnitureFootGeometry geometry = geometry(List.of(
                assembly(FurnitureCorner.FRONT_LEFT, "18", "50"),
                assembly(FurnitureCorner.FRONT_RIGHT, "1100", "50"),
                assembly(FurnitureCorner.REAR_LEFT, "18", "450"),
                assembly(FurnitureCorner.REAR_RIGHT, "1100", "450")));

        assertEquals(4, geometry.getAssemblies().size());
        assertThrows(IllegalArgumentException.class,
                () -> geometry(List.of(
                        geometry.getAssemblies().get(0),
                        geometry.getAssemblies().get(1),
                        geometry.getAssemblies().get(2))));
    }

    @Test
    void rejectsBlockThatDoesNotFullySupportFoot() {
        FurnitureFootPlacement foot = foot(
                FurnitureCorner.FRONT_LEFT,
                new BigDecimal("50"),
                new BigDecimal("50"));
        FurnitureBlockPlacement unsupportedBlock = new FurnitureBlockPlacement(
                FurnitureCorner.FRONT_LEFT,
                blockSpecification,
                new BigDecimal("18"),
                new BigDecimal("100"),
                new BigDecimal("0"),
                new BigDecimal("50"),
                new BigDecimal("118"),
                new BigDecimal("154"));

        assertThrows(IllegalArgumentException.class,
                () -> new FurnitureFootAssembly(foot, unsupportedBlock));
    }

    @Test
    void rejectsBlockNotTouchingInternalSideFace() {
        List<FurnitureFootAssembly> invalid = List.of(
                assemblyWithBlockX(
                        FurnitureCorner.FRONT_LEFT,
                        "19",
                        "50"),
                assembly(FurnitureCorner.FRONT_RIGHT, "1100", "50"),
                assembly(FurnitureCorner.REAR_LEFT, "18", "450"),
                assembly(FurnitureCorner.REAR_RIGHT, "1100", "450"));

        assertThrows(IllegalArgumentException.class,
                () -> geometry(invalid));
    }

    @Test
    void rejectsFootNotExtendingFromFloorToBaseUnderside() {
        FurnitureFootPlacement displacedFoot = new FurnitureFootPlacement(
                FurnitureCorner.FRONT_LEFT,
                footSpecification,
                new BigDecimal("50"),
                new BigDecimal("100"),
                new BigDecimal("50"),
                new BigDecimal("100"),
                BigDecimal.ONE,
                new BigDecimal("101"));
        FurnitureFootAssembly displaced = new FurnitureFootAssembly(
                displacedFoot,
                block(FurnitureCorner.FRONT_LEFT,
                        new BigDecimal("18"),
                        new BigDecimal("50")));

        assertThrows(IllegalArgumentException.class,
                () -> geometry(List.of(
                        displaced,
                        assembly(FurnitureCorner.FRONT_RIGHT, "1100", "50"),
                        assembly(FurnitureCorner.REAR_LEFT, "18", "450"),
                        assembly(FurnitureCorner.REAR_RIGHT, "1100", "450"))));
    }

    @Test
    void rejectsBlockIntersectingBackGroove() {
        List<FurnitureFootAssembly> assemblies = List.of(
                assembly(FurnitureCorner.FRONT_LEFT, "18", "50"),
                assembly(FurnitureCorner.FRONT_RIGHT, "1100", "50"),
                assembly(FurnitureCorner.REAR_LEFT, "18", "450"),
                assembly(FurnitureCorner.REAR_RIGHT, "1100", "450"));

        assertThrows(IllegalArgumentException.class,
                () -> new FurnitureFootGeometry(
                        footSpecification,
                        blockSpecification,
                        assemblies,
                        new BigDecimal("1200"),
                        new BigDecimal("550"),
                        new BigDecimal("18"),
                        new BigDecimal("18"),
                        new BigDecimal("118"),
                        new BigDecimal("495")));
    }

    @Test
    void rejectsIncorrectLeftExternalSetback() {
        assertThrows(IllegalArgumentException.class,
                () -> geometry(List.of(
                        assembly(FurnitureCorner.FRONT_LEFT,
                                "18", "100", "50", "100",
                                "49", "99", "50", "100"),
                        assembly(FurnitureCorner.FRONT_RIGHT, "1100", "50"),
                        assembly(FurnitureCorner.REAR_LEFT, "18", "450"),
                        assembly(FurnitureCorner.REAR_RIGHT, "1100", "450"))));
    }

    @Test
    void rejectsIncorrectRightExternalSetback() {
        assertThrows(IllegalArgumentException.class,
                () -> geometry(List.of(
                        assembly(FurnitureCorner.FRONT_LEFT, "18", "50"),
                        assembly(FurnitureCorner.FRONT_RIGHT,
                                "1100", "1182", "50", "100",
                                "1101", "1151", "50", "100"),
                        assembly(FurnitureCorner.REAR_LEFT, "18", "450"),
                        assembly(FurnitureCorner.REAR_RIGHT, "1100", "450"))));
    }

    @Test
    void rejectsIncorrectFrontExternalSetback() {
        assertThrows(IllegalArgumentException.class,
                () -> geometry(List.of(
                        assembly(FurnitureCorner.FRONT_LEFT,
                                "18", "100", "49", "99",
                                "50", "100", "49", "99"),
                        assembly(FurnitureCorner.FRONT_RIGHT,
                                "1100", "1182", "49", "99",
                                "1100", "1150", "49", "99"),
                        assembly(FurnitureCorner.REAR_LEFT, "18", "450"),
                        assembly(FurnitureCorner.REAR_RIGHT, "1100", "450"))));
    }

    @Test
    void rejectsIncorrectRearExternalSetback() {
        assertThrows(IllegalArgumentException.class,
                () -> geometry(List.of(
                        assembly(FurnitureCorner.FRONT_LEFT, "18", "50"),
                        assembly(FurnitureCorner.FRONT_RIGHT, "1100", "50"),
                        assembly(FurnitureCorner.REAR_LEFT,
                                "18", "100", "451", "501",
                                "50", "100", "451", "501"),
                        assembly(FurnitureCorner.REAR_RIGHT,
                                "1100", "1182", "451", "501",
                                "1100", "1150", "451", "501"))));
    }

    @Test
    void validatesBlockPlacementAboveBaseAndSymmetry() {
        FurnitureFootGeometry geometry = geometry(List.of(
                assembly(FurnitureCorner.FRONT_LEFT, "18", "50"),
                assembly(FurnitureCorner.FRONT_RIGHT, "1100", "50"),
                assembly(FurnitureCorner.REAR_LEFT, "18", "450"),
                assembly(FurnitureCorner.REAR_RIGHT, "1100", "450")));

        for (FurnitureFootAssembly assembly : geometry.getAssemblies()) {
            assertEquals(0, new BigDecimal("118")
                    .compareTo(assembly.getBlock().getMinimumZmm()));
            assertEquals(0, new BigDecimal("154")
                    .compareTo(assembly.getBlock().getMaximumZmm()));
            assertEquals(0, new BigDecimal("100")
                    .compareTo(assembly.getFoot().getMaximumZmm()));
        }
        assertEquals(0, new BigDecimal("28.5")
                .compareTo(geometry.getRearGrooveClearanceMm()));
    }

    @Test
    void derivesRearGrooveClearanceFromFrontToRearYAxis() {
        FurnitureFootGeometry geometry = geometry(List.of(
                assembly(FurnitureCorner.FRONT_LEFT, "18", "50"),
                assembly(FurnitureCorner.FRONT_RIGHT, "1100", "50"),
                assembly(FurnitureCorner.REAR_LEFT, "18", "450"),
                assembly(FurnitureCorner.REAR_RIGHT, "1100", "450")));

        BigDecimal rearBlockMaximumY = geometry.getAssemblies().stream()
                .filter(assembly -> assembly.getCorner()
                        == FurnitureCorner.REAR_LEFT
                        || assembly.getCorner()
                        == FurnitureCorner.REAR_RIGHT)
                .map(assembly -> assembly.getBlock().getMaximumYmm())
                .max(BigDecimal::compareTo)
                .orElseThrow();

        BigDecimal rearFaceY = new BigDecimal("550");
        BigDecimal grooveNearestEdgeY =
                rearFaceY.subtract(new BigDecimal("15"));
        BigDecimal grooveFrontEdgeY =
                grooveNearestEdgeY.subtract(new BigDecimal("6.5"));
        BigDecimal expectedClearance =
                grooveFrontEdgeY.subtract(rearBlockMaximumY);

        assertEquals(0, new BigDecimal("500").compareTo(rearBlockMaximumY));
        assertEquals(0, new BigDecimal("535").compareTo(grooveNearestEdgeY));
        assertEquals(0, new BigDecimal("528.5").compareTo(grooveFrontEdgeY));
        assertEquals(0, new BigDecimal("28.5").compareTo(expectedClearance));
        assertEquals(0, new BigDecimal("28.5")
                .compareTo(geometry.getRearGrooveClearanceMm()));
    }

    private FurnitureFootGeometry geometry(
            List<FurnitureFootAssembly> assemblies) {
        return new FurnitureFootGeometry(
                footSpecification,
                blockSpecification,
                assemblies,
                new BigDecimal("1200"),
                new BigDecimal("550"),
                new BigDecimal("18"),
                new BigDecimal("18"),
                new BigDecimal("118"),
                new BigDecimal("528.5"));
    }

    private FurnitureFootAssembly assembly(
            FurnitureCorner corner,
            String blockX,
            String blockY) {
        BigDecimal footX = corner == FurnitureCorner.FRONT_RIGHT
                || corner == FurnitureCorner.REAR_RIGHT
                ? new BigDecimal("1100")
                : new BigDecimal("50");
        return new FurnitureFootAssembly(
                foot(corner, footX, new BigDecimal(
                        blockY)),
                block(corner, new BigDecimal(blockX), new BigDecimal(blockY)));
    }

    private FurnitureFootAssembly assemblyWithBlockX(
            FurnitureCorner corner,
            String blockX,
            String blockY) {
        return assembly(corner, blockX, blockY);
    }

    private FurnitureFootAssembly assembly(
            FurnitureCorner corner,
            String blockMinX,
            String blockMaxX,
            String blockMinY,
            String blockMaxY,
            String footMinX,
            String footMaxX,
            String footMinY,
            String footMaxY) {
        return new FurnitureFootAssembly(
                foot(corner,
                        new BigDecimal(footMinX),
                        new BigDecimal(footMinY),
                        new BigDecimal(footMaxX),
                        new BigDecimal(footMaxY)),
                block(corner,
                        new BigDecimal(blockMinX),
                        new BigDecimal(blockMinY),
                        new BigDecimal(blockMaxX),
                        new BigDecimal(blockMaxY)));
    }

    private FurnitureFootPlacement foot(
            FurnitureCorner corner,
            BigDecimal minimumX,
            BigDecimal minimumY) {
        return new FurnitureFootPlacement(
                corner,
                footSpecification,
                minimumX,
                minimumX.add(new BigDecimal("50")),
                minimumY,
                minimumY.add(new BigDecimal("50")),
                BigDecimal.ZERO,
                new BigDecimal("100"));
    }

    private FurnitureFootPlacement foot(
            FurnitureCorner corner,
            BigDecimal minimumX,
            BigDecimal minimumY,
            BigDecimal maximumX,
            BigDecimal maximumY) {
        return new FurnitureFootPlacement(
                corner,
                footSpecification,
                minimumX,
                maximumX,
                minimumY,
                maximumY,
                BigDecimal.ZERO,
                new BigDecimal("100"));
    }

    private FurnitureBlockPlacement block(
            FurnitureCorner corner,
            BigDecimal minimumX,
            BigDecimal minimumY) {
        return new FurnitureBlockPlacement(
                corner,
                blockSpecification,
                minimumX,
                minimumX.add(new BigDecimal("82")),
                minimumY,
                minimumY.add(new BigDecimal("50")),
                new BigDecimal("118"),
                new BigDecimal("154"));
    }

    private FurnitureBlockPlacement block(
            FurnitureCorner corner,
            BigDecimal minimumX,
            BigDecimal minimumY,
            BigDecimal maximumX,
            BigDecimal maximumY) {
        return new FurnitureBlockPlacement(
                corner,
                blockSpecification,
                minimumX,
                maximumX,
                minimumY,
                maximumY,
                new BigDecimal("118"),
                new BigDecimal("154"));
    }
}
