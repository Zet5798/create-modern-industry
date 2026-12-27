package com.zet.modernindustry.machine.precisionassembler;

import com.zet.modernindustry.machine.IndustrialMachineBlock;
import com.zet.modernindustry.registry.ModBlockEntities;

import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Overhead Precision Assembler Gantry: sits 2 blocks above a Create {@code Basin}
 * holding Refined Plate + Gear + Electron Tube (+ Hydrogen in either the Basin
 * or its side glass buffer vial).
 */
public class PrecisionAssemblerBlock extends IndustrialMachineBlock<PrecisionAssemblerBlockEntity> {

    public PrecisionAssemblerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<PrecisionAssemblerBlockEntity> getBlockEntityClass() {
        return PrecisionAssemblerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends PrecisionAssemblerBlockEntity> getBlockEntityType() {
        return ModBlockEntities.PRECISION_ASSEMBLER.get();
    }
}
