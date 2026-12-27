package com.zet.modernindustry.machine.centrifuge;

import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.machine.IndustrialMachineBlockEntity;
import com.zet.modernindustry.registry.ModRecipeTypes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Overhead Centrifuge Spinner: zero hidden slots, zero internal tanks.
 * Sits 2 blocks above a Create {@code Basin}, plunging a spinning perforated
 * basket into the fluid below to separate copper nuggets / salt and water.
 */
public class CentrifugeBlockEntity extends IndustrialMachineBlockEntity {

    public CentrifugeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected ModRecipeTypes getRecipeType() {
        return ModRecipeTypes.CENTRIFUGE;
    }

    @Override
    protected float machineSpeedMultiplier() {
        return (float) ModConfig.CENTRIFUGE_SPEED_MULTIPLIER.get().doubleValue();
    }

    @Override
    protected SoundEvent getMachineSound() {
        return SoundEvents.GRINDSTONE_USE;
    }

    @Override
    protected void spawnProcessingParticles() {
        if (level == null || level.random.nextInt(2) != 0)
            return;
        double ang = level.random.nextDouble() * Math.PI * 2.0;
        double x = worldPosition.getX() + 0.5 + Math.cos(ang) * 0.25;
        double y = worldPosition.getY() - 1.25;
        double z = worldPosition.getZ() + 0.5 + Math.sin(ang) * 0.25;
        level.addParticle(ParticleTypes.SPLASH, x, y, z, Math.cos(ang) * 0.04, 0.05, Math.sin(ang) * 0.04);
    }
}
