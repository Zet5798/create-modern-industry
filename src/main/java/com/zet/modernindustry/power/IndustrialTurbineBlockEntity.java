package com.zet.modernindustry.power;

import java.util.List;

import javax.annotation.Nullable;

import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.registry.ModBlockEntities;
import com.zet.modernindustry.registry.ModBlocks;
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
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * Steam-driven factory turbine.
 *
 * <p>Operates in two seamless Create modes:</p>
 * <ul>
 *   <li><b>Pipe-fed Steam:</b> pipe {@code modernindustry:steam} (or any
 *       {@code #modernindustry:turbine_fuels} fluid) into any non-shaft face.</li>
 *   <li><b>Boiler-mounted:</b> bolt directly onto an active heated Create
 *       {@code Fluid Tank} multiblock (heated by {@link FuelBurnerBlock} or
 *       {@code Blaze Burner}) to draw steam power directly from the boiler!</li>
 * </ul>
 * <p>Spent steam can be condensed back to water in a fan-cooled
 * {@link ReactionVatBlock}. Low exhaust backpressure grants a 25% bonus.</p>
 */
public class IndustrialTurbineBlockEntity extends GeneratingKineticBlockEntity {

    public static final int STEAM_CAPACITY = 2000;
    public static final int EXHAUST_CAPACITY = 1000;
    private static final int POLL_INTERVAL = 10;
    private static final int MAX_BURN_INTERVAL = 1200;
    private static final int MAX_HEAT_PER_TURBINE = 4;
    private static final Direction[] WALLS = { Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST };

    public enum Status {
        NO_STEAM("no_steam"),
        EXHAUST_FULL("exhaust_full"),
        RUNNING("running");

        public final String key;

        Status(String key) {
            this.key = key;
        }
    }

    private final FluidTank steamTank = new FluidTank(STEAM_CAPACITY, IndustrialTurbineBlockEntity::isSteamFuel);
    private final FluidTank exhaustTank = new FluidTank(EXHAUST_CAPACITY,
            stack -> stack.getFluid() == ModFluids.SPENT_STEAM.getSource());
    private final TurbineFluidHandler fluidHandler = new TurbineFluidHandler();
    private final BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();

    private int allocatedHeat;
    private boolean checkOnLoad = true;
    private boolean tanksChanged;
    private int burnTimer = 0;
    private int soundTimer = 0;
    private int targetRpm = 0;
    private float targetSu = 0.0f;
    private float targetCapacity = 0.0f;
    private boolean boilerMounted = false;
    private boolean closedLoopBonus = false;
    private Status status = Status.NO_STEAM;

    public IndustrialTurbineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.INDUSTRIAL_TURBINE.get(),
                (be, side) -> {
                    BlockState state = be.getBlockState();
                    if (side != null && state.hasProperty(IndustrialTurbineBlock.FACING)
                            && side == state.getValue(IndustrialTurbineBlock.FACING)) {
                        return null;
                    }
                    return be.getFluidHandler(side);
                });
    }

    public static boolean isSteamFuel(FluidStack stack) {
        if (stack.isEmpty())
            return false;
        Fluid fluid = stack.getFluid();
        // Keep exhaust out even if a datapack includes it in a broad fuel tag.
        if (ModFluids.SPENT_STEAM.is(fluid) || ModFluids.VENT_GAS.is(fluid))
            return false;
        return fluid == ModFluids.STEAM.getSource() || fluid.defaultFluidState().is(ModTags.TURBINE_FUELS);
    }

    public IFluidHandler getFluidHandler(@Nullable Direction side) {
        return fluidHandler;
    }

    public Status getStatus() {
        return status;
    }

    public int getTargetRpm() {
        return targetRpm;
    }

    public float getAllocatedSu() {
        return targetSu;
    }

    public int getSteamAmount() {
        return steamTank.getFluidAmount();
    }

    public int getExhaustAmount() {
        return exhaustTank.getFluidAmount();
    }

    public boolean isBoilerMounted() {
        return boilerMounted;
    }

    public boolean hasClosedLoopBonus() {
        return closedLoopBonus;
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

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide)
            return;

        // Re-evaluate the whole plant on the same ticks so attachments share a budget.
        if (checkOnLoad || level.getGameTime() % POLL_INTERVAL == 0)
            refreshPower();

        if (status == Status.RUNNING) {
            int interval = ModConfig.clampTicks(ModConfig.TURBINE_STEAM_BURN_INTERVAL.get(), MAX_BURN_INTERVAL);
            // Persist timer progress without notifying neighboring comparators each tick.
            level.blockEntityChanged(worldPosition);
            if (++burnTimer >= (boilerMounted ? Math.max(4, interval) : interval)) {
                burnTimer = 0;
                // Exhaust is the reservation. Both tanks are private and cannot be
                // modified between these operations by an adjacent handler.
                boolean produced = exhaustTank.getSpace() > 0
                        && exhaustTank.fill(new FluidStack((Fluid) ModFluids.SPENT_STEAM.getSource(), 1),
                                IFluidHandler.FluidAction.EXECUTE) == 1;
                if (produced && !boilerMounted)
                    steamTank.drain(1, IFluidHandler.FluidAction.EXECUTE);
                tanksChanged |= produced;
                if (!boilerMounted && (!produced || steamTank.isEmpty() || exhaustTank.getSpace() == 0))
                    applyPower();
            }
        }

        if (status == Status.RUNNING && ++soundTimer >= 32) {
            soundTimer = 0;
            double vol = ModConfig.clampSoundVolume(ModConfig.SOUND_VOLUME.get());
            if (vol > 0.0) {
                level.playSound(null, worldPosition, SoundEvents.MINECART_RIDING, SoundSource.BLOCKS,
                        (float) (vol * 0.16), targetRpm >= 64 ? 1.15f : 0.85f);
            }
        }
    }

    private int boilerShare() {
        Direction facing = getBlockState().getValue(IndustrialTurbineBlock.FACING);
        BlockPos behind = probe.setWithOffset(worldPosition, facing.getOpposite());
        if (!level.isLoaded(behind) || !(level.getBlockEntity(behind) instanceof FluidTankBlockEntity tank)
                || !level.isLoaded(tank.getController()))
            return 0;
        FluidTankBlockEntity controller = tank.getControllerBE();
        if (controller == null || !controller.isController() || !controller.boiler.isActive())
            return 0;

        // isActive() only signals an engine or whistle. Each Create engine already
        // draws up to one whole level, leaving at most the surplus for turbines.
        var boiler = controller.boiler;
        int heat = Math.min(boiler.getTheoreticalHeatLevel(),
                Math.min(boiler.getMaxHeatLevelForBoilerSize(controller.getTotalTankSize()),
                        boiler.getMaxHeatLevelForWaterSupply()));
        int surplus = heat - boiler.attachedEngines;
        if (surplus <= 0)
            return 0;

        // Only the four exterior walls can carry a horizontal turbine. Order is
        // independent of tick order or chunk loading order. Give each turbine a
        // whole share, then assign the remainder from the bottom up.
        BlockPos origin = controller.getBlockPos();
        int width = controller.getWidth();
        int count = 0;
        int index = -1;
        for (int y = 0; y < controller.getHeight(); y++) {
            for (Direction side : WALLS) {
                for (int i = 0; i < width; i++) {
                    int x = side == Direction.WEST ? -1 : side == Direction.EAST ? width : i;
                    int z = side == Direction.NORTH ? -1 : side == Direction.SOUTH ? width : i;
                    probe.setWithOffset(origin, x, y, z);
                    if (!level.isLoaded(probe))
                        continue;
                    BlockState state = level.getBlockState(probe);
                    if (!state.is(ModBlocks.INDUSTRIAL_TURBINE.get())
                            || state.getValue(IndustrialTurbineBlock.FACING) != side)
                        continue;
                    if (probe.equals(worldPosition))
                        index = count;
                    // Beyond this point further attachments cannot receive a level.
                    if (++count >= surplus)
                        return index >= 0 ? 1 : 0;
                }
            }
        }
        if (index < 0)
            return 0;
        int share = surplus / count + (index < surplus % count ? 1 : 0);
        return Math.min(MAX_HEAT_PER_TURBINE, share);
    }

    public void refreshPower() {
        if (level == null || level.isClientSide)
            return;
        checkOnLoad = false;
        allocatedHeat = boilerShare();
        applyPower();
    }

    private boolean exhaustCanMix() {
        FluidStack exhaust = exhaustTank.getFluid();
        return exhaust.isEmpty() || (exhaust.getFluid() == ModFluids.SPENT_STEAM.getSource()
                && exhaust.isComponentsPatchEmpty());
    }

    private void applyPower() {
        int newRpm = 0;
        float newSu = 0.0f;
        boolean newBoiler = false;
        boolean newClosedLoop = false;
        Status newStatus = Status.NO_STEAM;

        double baseSu = ModConfig.effectiveTurbineBaseSu();
        double maxSu = ModConfig.effectiveTurbineMaxSu();

        if (allocatedHeat > 0) {
            newBoiler = true;
            newStatus = Status.RUNNING;
            newSu = (float) Math.min(maxSu, baseSu * allocatedHeat);
            newRpm = allocatedHeat >= 2 ? 64 : 32;
        } else if (exhaustTank.getSpace() == 0 || !exhaustCanMix()) {
            newStatus = Status.EXHAUST_FULL;
        } else if (isSteamFuel(steamTank.getFluid())) {
            newStatus = Status.RUNNING;
            newSu = (float) Math.min(maxSu, baseSu * 2.0);
            newRpm = 32;
        }

        // Closed-loop Rankine bonus: +25% SU while exhaust tank is actively kept drained (< 75% full)
        if (newStatus == Status.RUNNING && exhaustTank.getFluidAmount() < (EXHAUST_CAPACITY * 3) / 4) {
            newClosedLoop = true;
            newSu = (float) Math.min(maxSu, newSu * 1.25);
        }

        float newCap = newRpm > 0 ? (newSu / newRpm) : 0.0f;
        boolean speedChanged = newRpm != targetRpm;
        boolean capChanged = Math.abs(newCap - targetCapacity) > 0.01f;
        boolean metaChanged = newStatus != status || newBoiler != boilerMounted
                || newClosedLoop != closedLoopBonus || Math.abs(newSu - targetSu) > 0.01f;

        targetRpm = newRpm;
        targetSu = newSu;
        targetCapacity = newCap;
        boilerMounted = newBoiler;
        closedLoopBonus = newClosedLoop;
        status = newStatus;

        if (speedChanged)
            updateGeneratedRotation();
        else if (capChanged && hasNetwork() && getOrCreateNetwork() != null)
            notifyStressCapacityChange(targetCapacity);
        if (speedChanged || capChanged || metaChanged || tanksChanged) {
            tanksChanged = false;
            setChanged();
            sendData();
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        tooltip.add(Component.literal("    ")
                .append(Component.translatable("modernindustry.tooltip.machine.status"))
                .append(Component.literal(" "))
                .append(Component.translatable("modernindustry.tooltip.turbine.status." + status.key))
                .withStyle(status == Status.RUNNING ? ChatFormatting.GREEN : ChatFormatting.GOLD));
        tooltip.add(Component.literal("    ")
                .append(Component.translatable("modernindustry.tooltip.turbine.steam",
                        steamTank.getFluidAmount(), STEAM_CAPACITY))
                .withStyle(boilerMounted ? ChatFormatting.AQUA : ChatFormatting.WHITE));
        if (boilerMounted) {
            tooltip.add(Component.literal("    ")
                    .append(Component.translatable("modernindustry.tooltip.turbine.boiler_linked"))
                    .withStyle(ChatFormatting.AQUA));
        }
        if (closedLoopBonus) {
            tooltip.add(Component.literal("    ")
                    .append(Component.translatable("modernindustry.tooltip.turbine.closed_loop"))
                    .withStyle(ChatFormatting.GREEN));
        }
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("SteamTank", steamTank.writeToNBT(registries, new CompoundTag()));
        tag.put("ExhaustTank", exhaustTank.writeToNBT(registries, new CompoundTag()));
        tag.putInt("BurnTimer", burnTimer);
        tag.putInt("TargetRpm", targetRpm);
        tag.putFloat("TargetSu", targetSu);
        tag.putFloat("TargetCap", targetCapacity);
        tag.putBoolean("BoilerMounted", boilerMounted);
        tag.putBoolean("ClosedLoop", closedLoopBonus);
        tag.putString("Status", status.name());
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        steamTank.readFromNBT(registries, tag.getCompound("SteamTank"));
        if (steamTank.getFluidAmount() > STEAM_CAPACITY)
            steamTank.setFluid(steamTank.getFluid().copyWithAmount(STEAM_CAPACITY));
        exhaustTank.readFromNBT(registries, tag.getCompound("ExhaustTank"));
        // Earlier saves used live steam in both tanks. Only the exhaust is spent.
        if (!exhaustTank.isEmpty() && ModFluids.STEAM.is(exhaustTank.getFluid().getFluid())) {
            exhaustTank.setFluid(new FluidStack((Fluid) ModFluids.SPENT_STEAM.getSource(),
                    Math.min(EXHAUST_CAPACITY, exhaustTank.getFluidAmount())));
        } else if (exhaustTank.getFluidAmount() > EXHAUST_CAPACITY) {
            exhaustTank.setFluid(exhaustTank.getFluid().copyWithAmount(EXHAUST_CAPACITY));
        }
        checkOnLoad = true;
        burnTimer = Math.clamp(tag.getInt("BurnTimer"), 0, MAX_BURN_INTERVAL - 1);
        targetRpm = Math.clamp(tag.getInt("TargetRpm"), 0, 64);
        targetSu = (float) ModConfig.clampGeneratorSu(tag.getFloat("TargetSu"), 65536);
        targetCapacity = (float) ModConfig.clampGeneratorSu(tag.getFloat("TargetCap"), targetSu);
        boilerMounted = tag.getBoolean("BoilerMounted");
        closedLoopBonus = tag.getBoolean("ClosedLoop");
        try {
            status = Status.valueOf(tag.getString("Status"));
        } catch (IllegalArgumentException ignored) {
            status = Status.NO_STEAM;
        }
    }

    private void onTransfer() {
        if (level == null || level.isClientSide)
            return;
        // A pipe can transfer every tick. Only rescan the boiler on the regular poll.
        tanksChanged = true;
        if (checkOnLoad)
            refreshPower();
        else
            applyPower();
    }

    private final class TurbineFluidHandler implements IFluidHandler {
        @Override
        public int getTanks() {
            return 2;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return tank == 0 ? steamTank.getFluid() : exhaustTank.getFluid();
        }

        @Override
        public int getTankCapacity(int tank) {
            return tank == 0 ? STEAM_CAPACITY : EXHAUST_CAPACITY;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return tank == 0 && isSteamFuel(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            int filled = steamTank.fill(resource, action);
            if (filled > 0 && action.execute())
                onTransfer();
            return filled;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            FluidStack out = exhaustTank.drain(resource, action);
            if (!out.isEmpty() && action.execute())
                onTransfer();
            return out;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            FluidStack out = exhaustTank.drain(maxDrain, action);
            if (!out.isEmpty() && action.execute())
                onTransfer();
            return out;
        }
    }
}
