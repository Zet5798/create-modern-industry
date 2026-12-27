package com.zet.modernindustry.power;

import java.util.List;

import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.registry.ModBlockEntities;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModTags;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * Liquid-fueled crankcase with four optional radial cylinders.
 *
 * <ul>
 *   <li><b>Synthetic Fuel:</b> {@code 1024 SU @ 32 RPM}, burns {@code 1 mB / 4 ticks} (200 s / bucket).</li>
 *   <li><b>Hydrogen (emergency buffer):</b> {@code 256 SU @ 16 RPM}, burns {@code 7 mB / tick} by default
 *       (strictly less SU·ticks than electrolysis cost — no perpetual motion).</li>
 * </ul>
 */
public class FuelEngineBlockEntity extends GeneratingKineticBlockEntity {

    public static final int TANK_CAPACITY = 1000;

    public enum FuelMode {
        EMPTY("empty"),
        SYNTHETIC("synthetic"),
        HYDROGEN("hydrogen");

        public final String key;

        FuelMode(String key) {
            this.key = key;
        }
    }

    private SmartFluidTankBehaviour tankBehaviour;
    private static final Direction[] DIRECTIONS = Direction.values();
    private int cylinderMask;
    private int intakeMask;
    private boolean layoutDirty = true;
    // Chamber-ticks already used towards the next whole mB, including across fuel swaps.
    private int burnTimer = 0;
    private int soundTimer = 0;
    private FuelMode fuelMode = FuelMode.EMPTY;
    private int targetRpm = 0;
    private float targetCapacity = 0.0f;

    public FuelEngineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        tankBehaviour = new SmartFluidTankBehaviour(SmartFluidTankBehaviour.INPUT, this, 1, TANK_CAPACITY, true)
                .whenFluidUpdates(this::fuelChanged);
        behaviours.add(tankBehaviour);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.FUEL_ENGINE.get(),
                (be, side) -> {
                    BlockState state = be.getBlockState();
                    if (side != null && state.hasProperty(FuelEngineBlock.FACING)
                            && side == state.getValue(FuelEngineBlock.FACING)) {
                        return null;
                    }
                    return be.getTank();
                });
    }

    public IFluidHandler getTank() {
        return filteredHandler;
    }

    private final IFluidHandler filteredHandler = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return tankBehaviour.getPrimaryHandler().getFluidInTank(tank);
        }

        @Override
        public int getTankCapacity(int tank) {
            return TANK_CAPACITY;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return isAcceptedFuel(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (!isAcceptedFuel(resource))
                return 0;
            return tankBehaviour.getPrimaryHandler().fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return tankBehaviour.getPrimaryHandler().drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return tankBehaviour.getPrimaryHandler().drain(maxDrain, action);
        }
    };

    public static boolean isAcceptedFuel(FluidStack stack) {
        return isSyntheticFuel(stack) || isHydrogen(stack);
    }

    private static boolean isSyntheticFuel(FluidStack stack) {
        if (stack.isEmpty() || ModFluids.VENT_GAS.is(stack.getFluid()))
            return false;
        return stack.getFluid() == ModFluids.SYNTHETIC_FUEL.getSource()
                || (stack.getFluid().defaultFluidState().is(ModTags.ENGINE_FUELS)
                        && !stack.getFluid().defaultFluidState().is(ModTags.GASES));
    }

    private static boolean isHydrogen(FluidStack stack) {
        if (stack.isEmpty() || ModFluids.VENT_GAS.is(stack.getFluid()))
            return false;
        return stack.getFluid() == ModFluids.HYDROGEN.getSource()
                || (stack.getFluid().defaultFluidState().is(ModTags.ENGINE_FUELS)
                        && stack.getFluid().defaultFluidState().is(ModTags.GASES));
    }

    public FuelMode getFuelMode() {
        return fuelMode;
    }

    public FluidStack getStoredFluid() {
        return tankBehaviour.getPrimaryHandler().getFluid();
    }

    public int getTargetRpm() {
        return targetRpm;
    }

    @Override
    public float getGeneratedSpeed() {
        return targetRpm;
    }

    @Override
    public float calculateAddedStressCapacity() {
        this.lastCapacityProvided = targetCapacity;
        return targetCapacity;
    }

    public static int bit(Direction side) {
        return 1 << side.get3DDataValue();
    }

    public int getCylinderMask() {
        return cylinderMask;
    }

    public int getIntakeMask() {
        return intakeMask;
    }

    public int getCylinderCount() {
        return Integer.bitCount(cylinderMask);
    }

    private int pair(Direction side) {
        int both = bit(side) | bit(side.getOpposite());
        return (cylinderMask & both) == both ? 1 : 0;
    }

    public int getPairCount() {
        return pair(Direction.UP) + pair(Direction.NORTH) + pair(Direction.EAST);
    }

    public int getOutputSu() {
        return Math.round(targetRpm * targetCapacity);
    }

    void markLayoutDirty() {
        layoutDirty = true;
    }

    private int burnInterval() {
        return ModConfig.clampTicks(ModConfig.FUEL_ENGINE_SYNTHETIC_BURN_INTERVAL.get(), 1200);
    }

    private boolean canFire(int amount) {
        return amount * (long) burnInterval() >= burnTimer + 1 + getCylinderCount();
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide)
            return;

        // A fan may reverse or lose power without changing its block state.
        if (layoutDirty || (level.getGameTime() + worldPosition.asLong()) % 10 == 0)
            refreshPowerState();

        FluidTank raw = tankBehaviour.getPrimaryHandler();
        FluidStack stored = raw.getFluid();
        if (isSyntheticFuel(stored) && canFire(stored.getAmount())) {
            if (fuelMode != FuelMode.SYNTHETIC)
                updatePower(false);
            int interval = burnInterval();
            burnTimer += 1 + getCylinderCount();
            int amount = burnTimer / interval;
            burnTimer %= interval;
            level.blockEntityChanged(worldPosition);
            if (amount > 0) {
                raw.drain(amount, IFluidHandler.FluidAction.EXECUTE);
                setChanged();
            }
            if (!canFire(raw.getFluidAmount()))
                updatePower(false);
        } else if (isHydrogen(stored) && stored.getAmount() >= ModConfig.engineHydrogenDrain()) {
            if (fuelMode != FuelMode.HYDROGEN)
                updatePower(false);
            int drain = ModConfig.engineHydrogenDrain();
            raw.drain(drain, IFluidHandler.FluidAction.EXECUTE);
            setChanged();
            if (raw.getFluidAmount() < drain)
                updatePower(false);
        } else {
            if (fuelMode != FuelMode.EMPTY || targetRpm != 0)
                updatePower(false);
            return;
        }
        if (fuelMode != FuelMode.EMPTY && ++soundTimer >= 20) {
            soundTimer = 0;
            double vol = ModConfig.clampSoundVolume(ModConfig.SOUND_VOLUME.get());
            if (vol > 0.0) {
                level.playSound(null, worldPosition,
                        fuelMode == FuelMode.SYNTHETIC ? SoundEvents.FURNACE_FIRE_CRACKLE : SoundEvents.BUBBLE_COLUMN_BUBBLE_POP,
                        SoundSource.BLOCKS, (float) (vol * 0.25), fuelMode == FuelMode.SYNTHETIC ? 0.9f : 1.3f);
            }
        }
    }

    private void fuelChanged() {
        if (level != null && !level.isClientSide)
            updatePower(false);
    }

    public void refreshPowerState() {
        if (level == null || level.isClientSide || !getBlockState().hasProperty(FuelEngineBlock.FACING))
            return;
        layoutDirty = false;
        int cylinders = 0;
        int intakes = 0;
        var axis = getBlockState().getValue(FuelEngineBlock.FACING).getAxis();
        for (Direction side : DIRECTIONS) {
            if (side.getAxis() == axis)
                continue;
            BlockPos pos = worldPosition.relative(side);
            if (!level.hasChunkAt(pos))
                continue;
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof EngineCylinderBlock) || state.getValue(EngineCylinderBlock.FACING) != side)
                continue;
            cylinders |= bit(side);
            BlockPos vent = pos.relative(side);
            if (level.hasChunkAt(vent) && level.getBlockEntity(vent) instanceof EncasedFanBlockEntity fan
                    && Math.abs(fan.getSpeed()) >= ModConfig.ENGINE_INTAKE_RPM.get()
                    && fan.getAirFlowDirection() == side.getOpposite())
                intakes |= bit(side);
        }
        boolean changed = cylinderMask != cylinders || intakeMask != intakes;
        cylinderMask = cylinders;
        intakeMask = intakes;
        updatePower(changed);
    }

    private void updatePower(boolean layoutChanged) {
        FluidStack stored = tankBehaviour.getPrimaryHandler().getFluid();
        FuelMode newMode = FuelMode.EMPTY;
        int newRpm = 0;
        float newCap = 0.0f;

        if (isSyntheticFuel(stored) && canFire(stored.getAmount())) {
            newMode = FuelMode.SYNTHETIC;
            newRpm = ModConfig.effectiveFuelEngineSyntheticRpm();
            double multiplier = 1 + getCylinderCount() + getPairCount() * ModConfig.ENGINE_PAIR_BONUS.get()
                    + Integer.bitCount(intakeMask) * ModConfig.ENGINE_INTAKE_BONUS.get();
            double su = ModConfig.clampGeneratorSu(ModConfig.effectiveFuelEngineSyntheticSu() * multiplier, 65536);
            newCap = (float) (su / Math.max(1, newRpm));
        } else if (isHydrogen(stored) && stored.getAmount() >= ModConfig.engineHydrogenDrain()) {
            newMode = FuelMode.HYDROGEN;
            newRpm = ModConfig.effectiveFuelEngineHydrogenRpm();
            newCap = (float) (ModConfig.effectiveFuelEngineHydrogenSu() / Math.max(1, newRpm));
        }

        boolean speedChanged = newRpm != targetRpm;
        boolean capChanged = newCap != targetCapacity;
        boolean modeChanged = newMode != fuelMode;

        fuelMode = newMode;
        targetRpm = newRpm;
        targetCapacity = newCap;

        if (speedChanged) {
            updateGeneratedRotation();
        } else if (capChanged && hasNetwork() && getOrCreateNetwork() != null) {
            notifyStressCapacityChange(targetCapacity);
        }
        if (layoutChanged || speedChanged || capChanged || modeChanged) {
            setChanged();
            sendData();
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        FluidStack stored = getStoredFluid();
        tooltip.add(Component.literal("    ")
                .append(Component.translatable("modernindustry.tooltip.fuel_engine.mode." + fuelMode.key))
                .withStyle(fuelMode == FuelMode.EMPTY ? ChatFormatting.GRAY
                        : (fuelMode == FuelMode.SYNTHETIC ? ChatFormatting.AQUA : ChatFormatting.BLUE)));
        tooltip.add(Component.literal("    ")
                .append(Component.translatable("modernindustry.tooltip.fuel_engine.tank",
                        stored.getAmount(), TANK_CAPACITY))
                .withStyle(stored.isEmpty() ? ChatFormatting.GRAY : ChatFormatting.WHITE));
        tooltip.add(Component.translatable("modernindustry.tooltip.fuel_engine.output", getOutputSu(), targetRpm)
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("modernindustry.tooltip.fuel_engine.cylinders", getCylinderCount(),
                getPairCount(), Integer.bitCount(intakeMask)).withStyle(ChatFormatting.GOLD));
        if (isHydrogen(stored))
            tooltip.add(Component.translatable("modernindustry.tooltip.fuel_engine.bypass").withStyle(ChatFormatting.GRAY));
        else if (isSyntheticFuel(stored) && fuelMode == FuelMode.EMPTY)
            tooltip.add(Component.translatable("modernindustry.tooltip.fuel_engine.liquid_low").withStyle(ChatFormatting.YELLOW));
        else if (fuelMode == FuelMode.SYNTHETIC)
            tooltip.add(Component.translatable("modernindustry.tooltip.fuel_engine.rate", 1 + getCylinderCount(),
                    burnInterval()).withStyle(ChatFormatting.GRAY));
        if (isPlayerSneaking && !isHydrogen(stored)) {
            tooltip.add(Component.translatable("modernindustry.tooltip.fuel_engine.mount").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("modernindustry.tooltip.fuel_engine.air",
                    ModConfig.ENGINE_INTAKE_RPM.get()).withStyle(ChatFormatting.GRAY));
        }
        if (isHydrogen(stored) && stored.getAmount() < ModConfig.engineHydrogenDrain())
            tooltip.add(Component.translatable("modernindustry.tooltip.fuel_engine.refill",
                    ModConfig.engineHydrogenDrain()).withStyle(ChatFormatting.YELLOW));
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt("BurnTimer", burnTimer);
        tag.putInt("Cylinders", cylinderMask);
        tag.putInt("Intakes", intakeMask);
        tag.putString("Mode", fuelMode.name());
        tag.putInt("TargetRpm", targetRpm);
        tag.putFloat("TargetCap", targetCapacity);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        layoutDirty = !clientPacket;
        cylinderMask = tag.getInt("Cylinders") & 63;
        intakeMask = tag.getInt("Intakes") & cylinderMask;
        burnTimer = Math.clamp(tag.getInt("BurnTimer"), 0, 1199);
        try {
            fuelMode = FuelMode.valueOf(tag.getString("Mode"));
        } catch (IllegalArgumentException ignored) {
            fuelMode = FuelMode.EMPTY;
        }
        targetRpm = Math.clamp(tag.getInt("TargetRpm"), 0, 256);
        targetCapacity = (float) ModConfig.clampGeneratorSu(tag.getFloat("TargetCap"), 65536);
    }
}
