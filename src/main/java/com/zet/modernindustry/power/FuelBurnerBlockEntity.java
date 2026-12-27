package com.zet.modernindustry.power;

import java.util.List;

import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.power.FuelBurnerBlock.BurnerHeat;
import com.zet.modernindustry.registry.ModBlockEntities;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModTags;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * Combustion block entity for {@link FuelBurnerBlock}. Consumes liquid fuel
 * (Synthetic Fuel / {@code #modernindustry:engine_fuels}) and optional Oxygen
 * gas boost to supply continuous Create {@link BoilerHeater} heat.
 */
public class FuelBurnerBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {

    public static final int FUEL_CAPACITY = 1000;
    public static final int OXYGEN_CAPACITY = 500;

    private final FluidTank fuelTank = new FluidTank(FUEL_CAPACITY, FuelBurnerBlockEntity::isFuelFluid);
    private final FluidTank oxygenTank = new FluidTank(OXYGEN_CAPACITY, FuelBurnerBlockEntity::isOxygenFluid);
    private final BurnerFluidHandler fluidHandler = new BurnerFluidHandler();

    private BurnerHeat currentHeat = BurnerHeat.NONE;
    private int burnTimer = 0;
    private int oxygenTimer = 0;
    private int soundTimer = 0;
    private boolean gaugesDirty;

    public FuelBurnerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.FUEL_BURNER.get(),
                (be, side) -> be.fluidHandler);
    }

    /** Registers this block into Create's native {@link BoilerHeater#REGISTRY}. */
    public static void registerBoilerHeater() {
        BoilerHeater.REGISTRY.register(ModBlocks.FUEL_BURNER.get(), (level, pos, state) ->
                state.hasProperty(FuelBurnerBlock.HEAT_LEVEL)
                        ? BurnerHeat.from(state.getValue(FuelBurnerBlock.HEAT_LEVEL)).boilerHeat
                        : BoilerHeater.NO_HEAT);
    }

    public static boolean isFuelFluid(FluidStack stack) {
        if (stack.isEmpty() || ModFluids.VENT_GAS.is(stack.getFluid()))
            return false;
        Fluid syn = ModFluids.SYNTHETIC_FUEL.getSource();
        Fluid h2 = ModFluids.HYDROGEN.getSource();
        return FluidStack.isSameFluid(stack, new FluidStack(syn, 1))
                || FluidStack.isSameFluid(stack, new FluidStack(h2, 1))
                || stack.getFluid().defaultFluidState().is(ModTags.ENGINE_FUELS);
    }

    public static boolean isOxygenFluid(FluidStack stack) {
        if (stack.isEmpty())
            return false;
        Fluid o2 = ModFluids.OXYGEN.getSource();
        return FluidStack.isSameFluid(stack, new FluidStack(o2, 1));
    }

    public IFluidHandler getFluidHandler() {
        return fluidHandler;
    }

    public int getFuelAmount() {
        return fuelTank.getFluidAmount();
    }

    public int getOxygenAmount() {
        return oxygenTank.getFluidAmount();
    }

    public BurnerHeat getCurrentHeat() {
        return currentHeat;
    }

    public FluidStack getFuelFluid() {
        return fuelTank.getFluid();
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide)
            return;

        FluidStack fuel = fuelTank.getFluid();
        if (fuel.isEmpty() || ModFluids.VENT_GAS.is(fuel.getFluid())) {
            burnTimer = 0;
            oxygenTimer = 0;
            if (currentHeat != BurnerHeat.NONE)
                refreshHeatState();
            return;
        }

        // Preserve the interval between drains even if the chunk unloads mid-burn.
        level.blockEntityChanged(worldPosition);
        int fuelBefore = fuelTank.getFluidAmount();
        int oxygenBefore = oxygenTank.getFluidAmount();
        boolean isGasFuel = fuel.getFluid().defaultFluidState().is(ModTags.GASES);
        if (isGasFuel) {
            int drain = ModConfig.clampHydrogenDrain(ModConfig.FUEL_BURNER_HYDROGEN_DRAIN_PER_TICK.get());
            fuelTank.drain(drain, IFluidHandler.FluidAction.EXECUTE);
        } else {
            int interval = ModConfig.clampTicks(ModConfig.FUEL_BURNER_BURN_INTERVAL.get(), 1200);
            if (++burnTimer >= interval) {
                burnTimer = 0;
                fuelTank.drain(1, IFluidHandler.FluidAction.EXECUTE);
            }
            if (oxygenTank.getFluidAmount() > 0 && ++oxygenTimer >= Math.max(1, interval / 2)) {
                oxygenTimer = 0;
                oxygenTank.drain(1, IFluidHandler.FluidAction.EXECUTE);
            }
        }

        if (fuelBefore != fuelTank.getFluidAmount() || oxygenBefore != oxygenTank.getFluidAmount()) {
            setChanged();
            gaugesDirty = true;
        }
        refreshHeatState();
        if (gaugesDirty && level.getGameTime() % 10 == 0) {
            gaugesDirty = false;
            sendData();
        }

        if (currentHeat != BurnerHeat.NONE && ++soundTimer >= 24) {
            soundTimer = 0;
            double vol = ModConfig.clampSoundVolume(ModConfig.SOUND_VOLUME.get());
            if (vol > 0.0) {
                level.playSound(null, worldPosition, SoundEvents.BLASTFURNACE_FIRE_CRACKLE,
                        SoundSource.BLOCKS, (float) (vol * 0.25),
                        currentHeat == BurnerHeat.SEETHING ? 1.25f : 0.95f);
            }
            if (level instanceof ServerLevel sl) {
                sl.sendParticles(currentHeat == BurnerHeat.SEETHING ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
                        worldPosition.getX() + 0.5, worldPosition.getY() + 0.85, worldPosition.getZ() + 0.5,
                        2, 0.22, 0.08, 0.22, 0.01);
            }
        }
    }

    public void refreshHeatState() {
        if (level == null || level.isClientSide)
            return;
        FluidStack fuel = fuelTank.getFluid();
        BurnerHeat next;
        if (fuel.isEmpty() || ModFluids.VENT_GAS.is(fuel.getFluid())) {
            next = BurnerHeat.NONE;
        } else if (fuel.getFluid().defaultFluidState().is(ModTags.GASES)) {
            next = BurnerHeat.PASSIVE;
        } else if (oxygenTank.getFluidAmount() > 0) {
            next = BurnerHeat.SEETHING;
        } else {
            next = BurnerHeat.KINDLED;
        }

        // Old saves may have the correct NBT tier but no native Create heat property.
        BlockState state = getBlockState();
        boolean updateState = state.hasProperty(FuelBurnerBlock.HEAT_LEVEL)
                && state.getValue(FuelBurnerBlock.HEAT_LEVEL) != next.createHeat();
        if (next != currentHeat || updateState) {
            gaugesDirty = false;
            currentHeat = next;
            if (updateState) {
                level.setBlock(worldPosition, state.setValue(FuelBurnerBlock.HEAT_LEVEL, next.createHeat()), 3);
            }
            setChanged();
            sendData();
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        tooltip.add(Component.literal("    ")
                .append(Component.translatable("modernindustry.tooltip.fuel_burner.heat"))
                .append(Component.literal(" "))
                .append(Component.translatable("modernindustry.tooltip.fuel_burner.state." + currentHeat.serialized))
                .withStyle(switch (currentHeat) {
                    case SEETHING -> ChatFormatting.AQUA;
                    case KINDLED -> ChatFormatting.GOLD;
                    case PASSIVE -> ChatFormatting.YELLOW;
                    case NONE -> ChatFormatting.GRAY;
                }));
        tooltip.add(Component.literal("    ")
                .append(Component.translatable("modernindustry.tooltip.fuel_burner.fuel",
                        fuelTank.getFluidAmount(), FUEL_CAPACITY))
                .withStyle(fuelTank.isEmpty() ? ChatFormatting.GRAY : ChatFormatting.GREEN));
        tooltip.add(Component.literal("    ")
                .append(Component.translatable("modernindustry.tooltip.fuel_burner.oxygen",
                        oxygenTank.getFluidAmount(), OXYGEN_CAPACITY))
                .withStyle(oxygenTank.isEmpty() ? ChatFormatting.DARK_GRAY : ChatFormatting.AQUA));
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("FuelTank", fuelTank.writeToNBT(registries, new CompoundTag()));
        tag.put("OxygenTank", oxygenTank.writeToNBT(registries, new CompoundTag()));
        tag.putString("Heat", currentHeat.name());
        tag.putInt("BurnTimer", burnTimer);
        tag.putInt("OxygenTimer", oxygenTimer);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (tag.contains("FuelTank"))
            fuelTank.readFromNBT(registries, tag.getCompound("FuelTank"));
        if (tag.contains("OxygenTank"))
            oxygenTank.readFromNBT(registries, tag.getCompound("OxygenTank"));
        try {
            currentHeat = BurnerHeat.valueOf(tag.getString("Heat"));
        } catch (IllegalArgumentException ignored) {
            currentHeat = BurnerHeat.NONE;
        }
        burnTimer = Math.clamp(tag.getInt("BurnTimer"), 0, 1199);
        oxygenTimer = Math.clamp(tag.getInt("OxygenTimer"), 0, 599);
    }

    private void onTransfer() {
        BurnerHeat previous = currentHeat;
        refreshHeatState();
        if (currentHeat == previous) {
            setChanged();
            gaugesDirty = false;
            sendData();
        }
    }

    private final class BurnerFluidHandler implements IFluidHandler {
        @Override
        public int getTanks() {
            return 2;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return tank == 0 ? fuelTank.getFluid() : oxygenTank.getFluid();
        }

        @Override
        public int getTankCapacity(int tank) {
            return tank == 0 ? FUEL_CAPACITY : OXYGEN_CAPACITY;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return tank == 0 ? isFuelFluid(stack) : isOxygenFluid(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            int filled = 0;
            if (isOxygenFluid(resource))
                filled = oxygenTank.fill(resource, action);
            else if (isFuelFluid(resource))
                filled = fuelTank.fill(resource, action);
            if (filled > 0 && action.execute()) {
                onTransfer();
            }
            return filled;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            FluidStack out = isOxygenFluid(resource)
                    ? oxygenTank.drain(resource, action)
                    : fuelTank.drain(resource, action);
            if (!out.isEmpty() && action.execute()) {
                onTransfer();
            }
            return out;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            FluidStack out = fuelTank.drain(maxDrain, action);
            if (out.isEmpty())
                out = oxygenTank.drain(maxDrain, action);
            if (!out.isEmpty() && action.execute()) {
                onTransfer();
            }
            return out;
        }
    }
}
