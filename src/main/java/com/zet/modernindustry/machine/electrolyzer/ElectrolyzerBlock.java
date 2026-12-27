package com.zet.modernindustry.machine.electrolyzer;

import com.zet.modernindustry.machine.IndustrialMachineBlock;
import com.zet.modernindustry.registry.ModBlockEntities;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/**
 * Overhead Electrolyzer Head: sits 2 blocks above a Create {@code Basin}
 * holding water (or water + salt). Twin electrode rods dip down into the
 * Basin; gases collect in its top manifold ({@code UP}) while caustic liquid
 * remains in the Basin.
 */
public class ElectrolyzerBlock extends IndustrialMachineBlock<ElectrolyzerBlockEntity> {

    public static final DirectionProperty HORIZONTAL_FACING = FACING;

    public ElectrolyzerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<ElectrolyzerBlockEntity> getBlockEntityClass() {
        return ElectrolyzerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ElectrolyzerBlockEntity> getBlockEntityType() {
        return ModBlockEntities.ELECTROLYZER.get();
    }
}
