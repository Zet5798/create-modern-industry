package com.zet.modernindustry.machine.electrorefining;

import com.zet.modernindustry.machine.IndustrialMachineBlock;
import com.zet.modernindustry.registry.ModBlockEntities;

import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Overhead Electrorefining Hoist: sits 2 blocks above a Create {@code Basin}
 * containing Water or Caustic Solution and crushed raw ore. Lowers crushed ore
 * on an animated chain + cradle directly into the bath, sparks, and hoists
 * refined ingots back up.
 */
public class ElectrorefiningCellBlock extends IndustrialMachineBlock<ElectrorefiningCellBlockEntity> {

    public ElectrorefiningCellBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<ElectrorefiningCellBlockEntity> getBlockEntityClass() {
        return ElectrorefiningCellBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ElectrorefiningCellBlockEntity> getBlockEntityType() {
        return ModBlockEntities.ELECTROREFINING_CELL.get();
    }
}
