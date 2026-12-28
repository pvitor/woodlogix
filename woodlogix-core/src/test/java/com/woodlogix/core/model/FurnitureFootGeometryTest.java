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
}
