package com.zet.modernindustry.power.pacer;

import com.simibubi.create.foundation.block.IBE;
import com.zet.modernindustry.registry.PacerBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Insulated thermal battery multiblock ({@code 1x1x1} up to {@code 3x3x5}, max 45 blocks).
 * Stores cavity heat-equivalent with ~2%/MC day ambient loss and exposes Core Heat %
 * through Create's {@code ThresholdSwitchObservable} to auto-fire the next PACER pulse.
 */
public final class ThermalAccumulatorBlock extends Block implements IBE<ThermalAccumulatorBlockEntity> {
    public ThermalAccumulatorBlock(Properties properties) {
        super(properties);
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!level.isClientSide && !old.is(this))
            withBlockEntityDo(level, pos, ThermalAccumulatorBlockEntity::onPoolChanged);
    }

    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            ThermalAccumulatorBlockEntity be = getBlockEntity(level, pos);
            if (be != null) be.onRemovedFromPool();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override protected boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        ThermalAccumulatorBlockEntity be = getBlockEntity(level, pos);
        return be == null ? 0 : be.comparator();
    }

    @Override public Class<ThermalAccumulatorBlockEntity> getBlockEntityClass() { return ThermalAccumulatorBlockEntity.class; }

    @Override public BlockEntityType<? extends ThermalAccumulatorBlockEntity> getBlockEntityType() {
        return PacerBlockEntities.THERMAL_ACCUMULATOR.get();
    }
}
