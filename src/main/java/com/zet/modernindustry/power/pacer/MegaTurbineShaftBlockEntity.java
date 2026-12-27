package com.zet.modernindustry.power.pacer;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Heavy zero-impact kinetic shaft hub matched to the 5×5×1 Mega Steam Turbine. */
public final class MegaTurbineShaftBlockEntity extends KineticBlockEntity {
    public MegaTurbineShaftBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }
}
