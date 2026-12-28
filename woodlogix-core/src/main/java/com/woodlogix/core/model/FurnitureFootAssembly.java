package com.woodlogix.core.model;

import lombok.Getter;

import java.util.Objects;

@Getter
public final class FurnitureFootAssembly {
    private final FurnitureCorner corner;
    private final FurnitureFootPlacement foot;
    private final FurnitureBlockPlacement block;

    public FurnitureFootAssembly(
            FurnitureFootPlacement foot,
            FurnitureBlockPlacement block) {
        this.foot = Objects.requireNonNull(foot, "foot must not be null");
        this.block = Objects.requireNonNull(block, "block must not be null");
        this.corner = foot.getCorner();
        if (foot.getCorner() != block.getCorner()) {
            throw new IllegalArgumentException(
                    "Foot and reinforcement block must use the same corner");
        }
        if (!block.fullySupports(foot)) {
            throw new IllegalArgumentException(
                    "Reinforcement block must fully support the foot footprint");
        }
    }
}
