package com.zet.modernindustry.power.pacer;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Transparent armored observation window. Extends {@link PacerPartBlock} so all
 * assembly/wrench/validator checks stay identical, while culling interior faces
 * between adjacent viewports so merged glass walls look seamless.
 */
public class ArmoredViewportBlock extends PacerPartBlock {
    public ArmoredViewportBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacent, Direction side) {
        return (adjacent.is(this) && adjacent.getValue(ASSEMBLED) == state.getValue(ASSEMBLED))
                || super.skipRendering(state, adjacent, side);
    }
}
