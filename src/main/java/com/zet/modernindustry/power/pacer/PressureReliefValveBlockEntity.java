package com.zet.modernindustry.power.pacer;

import java.util.List;

import org.joml.Vector3f;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.zet.modernindustry.ModConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Passive dome-mounted relief valve driven by its owning {@link PacerConsoleBlockEntity}.
 * Bleeds excess Vent Gas into the sealed Containment Dome atmosphere (purple plume + hiss).
 */
public class PressureReliefValveBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    private static final DustColorTransitionOptions VAPOR = new DustColorTransitionOptions(
            new Vector3f(.65f, .24f, 1f), new Vector3f(.87f, .78f, 1f), 1.55f);
    private static final int VENT_DURATION = 20;
    private int ventTicks;
    private int domePressure;
    private boolean domeSealed;

    public PressureReliefValveBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public boolean isVenting() { return ventTicks > 0; }

    void triggerVent(ServerLevel level, int amount, int totalDomePressure, boolean sealed) {
        domePressure = totalDomePressure;
        domeSealed = sealed;
        ventTicks = VENT_DURATION;
        if (!getBlockState().getValue(PressureReliefValveBlock.VENTING)) {
            level.setBlock(worldPosition, getBlockState().setValue(PressureReliefValveBlock.VENTING, true),
                    Block.UPDATE_CLIENTS);
        }
        level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS,
                .7f * ModConfig.SOUND_VOLUME.get().floatValue(), 1.35F);
        level.sendParticles(VAPOR, worldPosition.getX() + 0.5, worldPosition.getY() + 1.05,
                worldPosition.getZ() + 0.5, Math.min(10, 3 + amount / 100), .1, .2, .1, .03);
        notifyUpdate();
    }

    void updateStatus(int totalDomePressure, boolean sealed) {
        if (domePressure == totalDomePressure && domeSealed == sealed) return;
        domePressure = totalDomePressure;
        domeSealed = sealed;
        notifyUpdate();
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || ventTicks <= 0) return;
        if (level.isClientSide) {
            if (getBlockState().getValue(PressureReliefValveBlock.VENTING)) {
                double x = worldPosition.getX() + .5, z = worldPosition.getZ() + .5;
                double y = worldPosition.getY() + 1 + .2 * lift(0);
                double dx = level.random.nextGaussian() * .08, dz = level.random.nextGaussian() * .08;
                level.addParticle(ParticleTypes.WHITE_SMOKE, x + dx, y, z + dz, dx * .12, .12, dz * .12);
                if (ventTicks % 3 == 0)
                    level.addParticle(ParticleTypes.CLOUD, x, y + .25, z, dx * .08, .11, dz * .08);
                level.addParticle(VAPOR, x - dx, y + level.random.nextDouble() * .6, z - dz, 0, .13, 0);
            }
            --ventTicks;
            return;
        }
        setChanged();
        if (--ventTicks == 0) {
            if (getBlockState().getValue(PressureReliefValveBlock.VENTING)) {
                level.setBlock(worldPosition, getBlockState().setValue(PressureReliefValveBlock.VENTING, false),
                        Block.UPDATE_CLIENTS);
            }
            notifyUpdate();
        }
    }

    public float lift(float partialTick) {
        float remaining = ventTicks - partialTick;
        float t = Math.clamp(Math.min((VENT_DURATION - remaining) / 3f, remaining / 5f), 0f, 1f);
        return t * t * (3 - 2 * t);
    }

    public MutableComponent sealLabel() {
        return Component.translatable(domeSealed
                ? "modernindustry.pacer.relief.sealed" : "modernindustry.pacer.relief.open");
    }

    public MutableComponent pressureLabel() {
        return Component.translatable("modernindustry.pacer.relief.pressure", domePressure);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        tooltip.add(sealLabel());
        tooltip.add(pressureLabel());
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider reg, boolean clientPacket) {
        super.write(tag, reg, clientPacket);
        tag.putInt("VentTicks", ventTicks);
        tag.putInt("DomePressure", domePressure);
        tag.putBoolean("DomeSealed", domeSealed);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider reg, boolean clientPacket) {
        super.read(tag, reg, clientPacket);
        ventTicks = Math.clamp(tag.getInt("VentTicks"), 0, VENT_DURATION);
        domePressure = Math.max(0, tag.getInt("DomePressure"));
        domeSealed = tag.getBoolean("DomeSealed");
    }
}
