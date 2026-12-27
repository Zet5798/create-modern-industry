package com.zet.modernindustry.machine.centrifuge;

import com.zet.modernindustry.machine.IndustrialMachineBlock;
import com.zet.modernindustry.registry.ModBlockEntities;

import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Overhead Centrifuge Spinner: sits 2 blocks above a Create {@code Basin} and
 * lowers a high-speed perforated basket into the liquid below.
 */
public class CentrifugeBlock extends IndustrialMachineBlock<CentrifugeBlockEntity> {

    public CentrifugeBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<CentrifugeBlockEntity> getBlockEntityClass() {
        return CentrifugeBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CentrifugeBlockEntity> getBlockEntityType() {
        return ModBlockEntities.CENTRIFUGE.get();
    }
}
