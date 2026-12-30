package com.zet.modernindustry.power.pacer;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Transparent armored observation window. Extends {@link PacerPartBlock} so all
 * assembly/wrench/validator checks stay identical, while culling interior faces
 * between adjacent viewports so merged glass walls look seamless.
 *
 * <p>{@link #HEAT_LEVEL} emits real vanilla block light ({@code 0/4/8/12/15}) reflecting
 * the subterranean cavity thermal state with zero extra BlockEntities.</p>
 */
public class ArmoredViewportBlock extends PacerPartBlock {
    public static final IntegerProperty HEAT_LEVEL = IntegerProperty.create("heat_level", 0, 4);

    public ArmoredViewportBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HEAT_LEVEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(HEAT_LEVEL);
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacent, Direction side) {
        return (adjacent.is(this) && adjacent.getValue(ASSEMBLED) == state.getValue(ASSEMBLED))
                || super.skipRendering(state, adjacent, side);
    }
}
