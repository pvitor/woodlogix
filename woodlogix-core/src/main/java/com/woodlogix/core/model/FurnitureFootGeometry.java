package com.woodlogix.core.model;

import lombok.Getter;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;

@Getter
public final class FurnitureFootGeometry {
    private final FurnitureFootSpecification footSpecification;
    private final FurnitureBlockSpecification blockSpecification;
    private final List<FurnitureFootAssembly> assemblies;
    private final BigDecimal externalWidthMm;
    private final BigDecimal externalDepthMm;
    private final BigDecimal sideThicknessMm;
    private final BigDecimal baseThicknessMm;
    private final BigDecimal baseUpperFaceMm;
    private final BigDecimal rearGrooveClearanceMm;

    public FurnitureFootGeometry(
            FurnitureFootSpecification footSpecification,
            FurnitureBlockSpecification blockSpecification,
            List<FurnitureFootAssembly> assemblies,
            BigDecimal externalWidthMm,
            BigDecimal externalDepthMm,
            BigDecimal sideThicknessMm,
            BigDecimal baseThicknessMm,
            BigDecimal baseUpperFaceMm,
            BigDecimal backGrooveFrontEdgeMm) {
        this.footSpecification = Objects.requireNonNull(
                footSpecification, "footSpecification must not be null");
        this.blockSpecification = Objects.requireNonNull(
                blockSpecification, "blockSpecification must not be null");
        Objects.requireNonNull(assemblies, "assemblies must not be null");
        this.assemblies = List.copyOf(assemblies);
        if (assemblies.size() != 4) {
            throw new IllegalArgumentException(
                    "Furniture foot geometry requires four assemblies");
        }
        EnumSet<FurnitureCorner> corners = EnumSet.noneOf(FurnitureCorner.class);
        for (FurnitureFootAssembly assembly : assemblies) {
            Objects.requireNonNull(assembly, "assemblies must not contain null");
            if (!corners.add(assembly.getCorner())) {
                throw new IllegalArgumentException(
                        "Each furniture corner must occur exactly once");
            }
            if (!assembly.getFoot().getSpecification().equals(footSpecification)
                    || !assembly.getBlock().getSpecification()
                    .equals(blockSpecification)) {
                throw new IllegalArgumentException(
                        "Assemblies must use the declared specifications");
            }
        }
        if (corners.size() != FurnitureCorner.values().length) {
            throw new IllegalArgumentException(
                    "All four furniture corners are required");
        }
        this.externalWidthMm = requirePositive(
                externalWidthMm, "externalWidthMm").stripTrailingZeros();
        this.externalDepthMm = requirePositive(
                externalDepthMm, "externalDepthMm").stripTrailingZeros();
        this.sideThicknessMm = requirePositive(
                sideThicknessMm, "sideThicknessMm").stripTrailingZeros();
        this.baseThicknessMm = requirePositive(
                baseThicknessMm, "baseThicknessMm").stripTrailingZeros();
        this.baseUpperFaceMm = requirePositive(
                baseUpperFaceMm, "baseUpperFaceMm").stripTrailingZeros();
        for (FurnitureFootAssembly assembly : assemblies) {
            validateInsideFurniture(assembly);
            validateSideContact(assembly);
            validateFootSetback(assembly);
            if (assembly.getFoot().getMinimumZmm().compareTo(BigDecimal.ZERO) != 0
                    || assembly.getFoot().getMaximumZmm().compareTo(
                    baseUpperFaceMm.subtract(baseThicknessMm)) != 0) {
                throw new IllegalArgumentException(
                        "Foot must extend from the floor to the underside of the base");
            }
            if (assembly.getBlock().getMinimumZmm()
                    .compareTo(baseUpperFaceMm) != 0) {
                throw new IllegalArgumentException(
                        "Block must rest on the upper face of the base");
            }
            if (assembly.getBlock().getMinimumZmm()
                    .compareTo(assembly.getFoot().getMaximumZmm()) <= 0) {
                throw new IllegalArgumentException(
                        "Block must remain above the foot and base assembly");
            }
        }

        validateSymmetry();
        // In the Balcao 01 Y convention, Y=0 is the external front face,
        // Y=externalDepth is the external rear face, and Y grows front to rear.
        BigDecimal rearBlockEdge = assemblies.stream()
                .filter(assembly -> assembly.getCorner()
                        == FurnitureCorner.REAR_LEFT
                        || assembly.getCorner() == FurnitureCorner.REAR_RIGHT)
                .map(assembly -> assembly.getBlock().getMaximumYmm())
                .max(BigDecimal::compareTo)
                .orElseThrow();
        BigDecimal derivedClearance = requirePositive(
                backGrooveFrontEdgeMm, "backGrooveFrontEdgeMm")
                .subtract(rearBlockEdge);
        if (derivedClearance.signum() < 0) {
            throw new IllegalArgumentException(
                    "Rear reinforcement block intersects the back panel channel");
        }
        this.rearGrooveClearanceMm = derivedClearance.stripTrailingZeros();
    }

    private void validateInsideFurniture(FurnitureFootAssembly assembly) {
        if (assembly.getFoot().getMaximumXmm().compareTo(externalWidthMm) > 0
                || assembly.getFoot().getMaximumYmm()
                .compareTo(externalDepthMm) > 0
                || assembly.getBlock().getMaximumXmm()
                .compareTo(externalWidthMm) > 0
                || assembly.getBlock().getMaximumYmm()
                .compareTo(externalDepthMm) > 0) {
            throw new IllegalArgumentException(
                    "Foot and block must remain inside furniture projection");
        }
    }

    private void validateSideContact(FurnitureFootAssembly assembly) {
        boolean left = assembly.getCorner() == FurnitureCorner.FRONT_LEFT
                || assembly.getCorner() == FurnitureCorner.REAR_LEFT;
        if (left
                && assembly.getBlock().getMinimumXmm()
                .compareTo(sideThicknessMm) != 0) {
            throw new IllegalArgumentException(
                    "Left block must touch the internal face of the left side");
        }
        if (!left
                && assembly.getBlock().getMaximumXmm()
                .compareTo(externalWidthMm.subtract(sideThicknessMm)) != 0) {
            throw new IllegalArgumentException(
                    "Right block must touch the internal face of the right side");
        }
    }

    private void validateFootSetback(FurnitureFootAssembly assembly) {
        BigDecimal expectedSetback =
                footSpecification.getExternalSetbackMm();
        FurnitureFootPlacement foot = assembly.getFoot();
        switch (assembly.getCorner()) {
            case FRONT_LEFT:
                if (foot.getMinimumXmm().compareTo(expectedSetback) != 0
                    || foot.getMinimumYmm().compareTo(expectedSetback) != 0) {
                    throw new IllegalArgumentException(
                        "Left frontal foot setback must match externalSetbackMm");
                }
                break;
            case FRONT_RIGHT:
                if (externalWidthMm.subtract(foot.getMaximumXmm())
                    .compareTo(expectedSetback) != 0
                    || foot.getMinimumYmm().compareTo(expectedSetback) != 0) {
                    throw new IllegalArgumentException(
                        "Right frontal foot setback must match externalSetbackMm");
                }
                break;
            case REAR_LEFT:
                if (foot.getMinimumXmm().compareTo(expectedSetback) != 0
                    || externalDepthMm.subtract(foot.getMaximumYmm())
                    .compareTo(expectedSetback) != 0) {
                    throw new IllegalArgumentException(
                        "Left rear foot setback must match externalSetbackMm");
                }
                break;
            case REAR_RIGHT:
                if (externalWidthMm.subtract(foot.getMaximumXmm())
                    .compareTo(expectedSetback) != 0
                    || externalDepthMm.subtract(foot.getMaximumYmm())
                    .compareTo(expectedSetback) != 0) {
                    throw new IllegalArgumentException(
                        "Right rear foot setback must match externalSetbackMm");
                }
                break;
        }
    }

    private void validateSymmetry() {
        FurnitureFootAssembly frontLeft = assembly(FurnitureCorner.FRONT_LEFT);
        FurnitureFootAssembly frontRight = assembly(FurnitureCorner.FRONT_RIGHT);
        FurnitureFootAssembly rearLeft = assembly(FurnitureCorner.REAR_LEFT);
        FurnitureFootAssembly rearRight = assembly(FurnitureCorner.REAR_RIGHT);
        requireMirroredX(frontLeft, frontRight);
        requireMirroredX(rearLeft, rearRight);
        requireMirroredY(frontLeft, rearLeft);
        requireMirroredY(frontRight, rearRight);
    }

    private void requireMirroredX(
            FurnitureFootAssembly left,
            FurnitureFootAssembly right) {
        if (left.getFoot().getMinimumXmm().compareTo(
                externalWidthMm.subtract(right.getFoot().getMaximumXmm())) != 0
                || left.getBlock().getMinimumXmm().compareTo(
                externalWidthMm.subtract(right.getBlock().getMaximumXmm())) != 0) {
            throw new IllegalArgumentException(
                    "Foot geometry must be symmetric across width");
        }
    }

    private void requireMirroredY(
            FurnitureFootAssembly front,
            FurnitureFootAssembly rear) {
        if (front.getFoot().getMinimumYmm().compareTo(
                externalDepthMm.subtract(rear.getFoot().getMaximumYmm())) != 0
                || front.getBlock().getMinimumYmm().compareTo(
                externalDepthMm.subtract(rear.getBlock().getMaximumYmm())) != 0) {
            throw new IllegalArgumentException(
                    "Foot geometry must be symmetric across depth");
        }
    }

    private FurnitureFootAssembly assembly(FurnitureCorner corner) {
        return assemblies.stream()
                .filter(assembly -> assembly.getCorner() == corner)
                .findFirst()
                .orElseThrow();
    }

    private static BigDecimal requirePositive(BigDecimal value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.signum() <= 0) {
            throw new IllegalArgumentException(field + " must be positive");
        }
        return value;
    }

    private static BigDecimal requireNonNegative(BigDecimal value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.signum() < 0) {
            throw new IllegalArgumentException(
                    field + " must not be negative");
        }
        return value;
    }
}
