package com.zet.modernindustry.power.pacer;

import com.simibubi.create.foundation.block.IBE;
import com.zet.modernindustry.registry.PacerBlockEntities;

import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Anchors the surface Containment Dome directly above a vertical {@link BoreholeCasingBlock}
 * shaft and exposes horizontal surface manifold ports (cooled salt in, superheated salt out,
 * Vent Gas out) so players keep all Create pumping cleanly on the surface.
 */
public class WellheadFlangeBlock extends Block implements IBE<WellheadFlangeBlockEntity>, PacerWrenchable {
    public static final BooleanProperty ASSEMBLED = PacerPartBlock.ASSEMBLED;

    public WellheadFlangeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ASSEMBLED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ASSEMBLED);
    }

    @Override
    public boolean canDisconnect(BlockState state, UseOnContext context) {
        return !state.getValue(ASSEMBLED);
    }

    @Override public Class<WellheadFlangeBlockEntity> getBlockEntityClass() { return WellheadFlangeBlockEntity.class; }
    @Override public BlockEntityType<? extends WellheadFlangeBlockEntity> getBlockEntityType() {
        return PacerBlockEntities.WELLHEAD_FLANGE.get();
    }
}
