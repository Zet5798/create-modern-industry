package com.zet.modernindustry.power.pacer;

import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Passive cladding has no block entity and never polls the console. */
public class PacerPartBlock extends Block implements PacerWrenchable {
    public static final BooleanProperty ASSEMBLED = BooleanProperty.create("assembled");

    public PacerPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ASSEMBLED, false));
    }

    @Override
    public boolean canDisconnect(BlockState state, UseOnContext context) {
        return !state.getValue(ASSEMBLED);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ASSEMBLED);
    }
}
