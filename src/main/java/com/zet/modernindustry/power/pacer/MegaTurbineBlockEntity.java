package com.zet.modernindustry.power.pacer;

import java.util.List;

import javax.annotation.Nullable;

import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.power.IndustrialTurbineBlockEntity;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.PacerBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** One center bearing owns all fluid, rotation and stress for a 5×5×1 hollow turbine ring. */
public final class MegaTurbineBlockEntity extends GeneratingKineticBlockEntity {
    public static final int CAPACITY = 32000;
    public static final int RPM = 64;
    private static final int SUPERCRITICAL_BURST_TICKS = 5;
    private static final int SUPERCRITICAL_BURST_MB = 8;
    private static final int PRESSURIZED_DRAIN_PER_TICK = 4;
    private static final int MAX_STAGES = 3;
    private static final int CASING_COUNT = 16;
    private static final int INTERIOR_COUNT = 8;
    private final BlockPos[] casing = new BlockPos[CASING_COUNT];
    private final BlockPos[] interior = new BlockPos[INTERIOR_COUNT];
    private final BlockPos inlet;
    private final BlockPos outlet;
    private final PowerPort steam = new PowerPort(CAPACITY, true,
            MegaTurbineBlockEntity::isMegaFuel, this::hasInlet, this::changed);
    private final PowerPort exhaust = new PowerPort(CAPACITY, false,
            MegaTurbineBlockEntity::isExhaustFluid, this::hasOutlet, this::changed);
    private Direction layoutFacing;
    private boolean assembled;
    private boolean closedLoop;
    private int stages = 1;
    private float allocatedSu;
    private int scTicks;
    private int scReserved;
    private boolean dirty;

    public static boolean isMegaFuel(net.neoforged.neoforge.fluids.FluidStack stack) {
        return !stack.isEmpty() && (stack.getFluid() == ModFluids.SUPERCRITICAL_STEAM.getSource()
                || stack.getFluid() == ModFluids.PRESSURIZED_STEAM.getSource()
                || IndustrialTurbineBlockEntity.isSteamFuel(stack));
    }

    public static boolean isExhaustFluid(net.neoforged.neoforge.fluids.FluidStack stack) {
        if (stack.isEmpty()) return false;
        var f = stack.getFluid();
        return f == ModFluids.SPENT_STEAM.getSource()
                || f == ModFluids.STEAM.getSource()
                || f == ModFluids.PRESSURIZED_STEAM.getSource();
    }

    public MegaTurbineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        inlet = pos.above(2);
        outlet = pos.below(2);
    }

    private boolean hasInlet() { return hasFitting(inlet); }
    private boolean hasOutlet() { return hasFitting(outlet); }

    private boolean hasFitting(BlockPos pos) {
        return !isRemoved() && level != null && level.isLoaded(pos)
                && level.getBlockState(pos).is(PacerBlocks.MEGA_TURBINE_CASING.get());
    }

    @Nullable
    public IFluidHandler getFluidHandler(@Nullable Direction side) {
        if (side == Direction.UP) return steam;
        if (side == Direction.DOWN) return exhaust;
        return null;
    }

    public int getSteamAmount() { return steam.amount(); }
    public int getExhaustAmount() { return exhaust.amount(); }
    public boolean isAssembled() { return assembled; }
    public boolean hasClosedLoopBonus() { return closedLoop; }
    public int getStages() { return stages; }
    public float getAllocatedSu() { return allocatedSu; }
    public int comparator() {
        boolean supercritical = scTicks > 0 || steam.fluid() == ModFluids.SUPERCRITICAL_STEAM.getSource();
        double baseMax = supercritical ? ModConfig.megaTurbineTier2Su() : ModConfig.megaTurbineMaxSu();
        double stageMult = 1.0 + (stages - 1) * ModConfig.megaTurbineStageBonus();
        double denom = Math.max(1.0, ModConfig.clampGeneratorSu(baseMax * stageMult, 524288.0));
        return Math.clamp((int) Math.ceil(15 * allocatedSu / denom), 0, 15);
    }
    @Override public float getGeneratedSpeed() { return allocatedSu > 0 ? RPM : 0; }
    @Override public float calculateAddedStressCapacity() {
        lastCapacityProvided = allocatedSu / RPM;
        return lastCapacityProvided;
    }

    private void changed() {
        dirty = true;
        setChanged();
    }

    private void cacheLayout(Direction front) {
        layoutFacing = front;
        int outer = 0;
        int inner = 0;
        Direction right = front.getClockWise();
        for (int side = -2; side <= 2; side++)
            for (int height = -2; height <= 2; height++) {
                if (side == 0 && height == 0)
                    continue;
                BlockPos target = worldPosition.relative(right, side).above(height);
                if (Math.abs(side) == 2 || Math.abs(height) == 2)
                    casing[outer++] = target;
                else
                    interior[inner++] = target;
            }
    }

    // Check the 16 outer frame casings and require the inner 3×3 ring to stay clear air.
    private boolean complete() {
        Direction front = getBlockState().getValue(MegaTurbineBlock.FACING);
        if (layoutFacing != front)
            cacheLayout(front);
        for (var pos : interior) {
            if (!level.isLoaded(pos) || !level.getBlockState(pos).isAir())
                return false;
        }
        for (var pos : casing)
            if (!hasFitting(pos))
                return false;
        return true;
    }

    private int countStages() {
        Direction front = getBlockState().getValue(MegaTurbineBlock.FACING);
        Direction rear = front.getOpposite();
        Direction right = front.getClockWise();
        int count = 1;
        for (int s = 1; s < MAX_STAGES; s++) {
            BlockPos hub = worldPosition.relative(rear, s);
            if (!level.isLoaded(hub) || !level.getBlockState(hub).is(PacerBlocks.MEGA_TURBINE_SHAFT.get())
                    || level.getBlockState(hub).getValue(MegaTurbineShaftBlock.AXIS) != front.getAxis())
                break;
            boolean ok = true;
            for (int side = -2; side <= 2 && ok; side++) {
                for (int height = -2; height <= 2; height++) {
                    if (side == 0 && height == 0) continue;
                    BlockPos target = hub.relative(right, side).above(height);
                    if (Math.abs(side) == 2 || Math.abs(height) == 2) {
                        if (!hasFitting(target)) { ok = false; break; }
                    } else if (!level.isLoaded(target) || !level.getBlockState(target).isAir()) {
                        ok = false; break;
                    }
                }
            }
            if (!ok) break;
            count++;
        }
        return count;
    }

    private net.minecraft.world.level.material.Fluid exhaustFluidFor(boolean supercritical, boolean pressurized) {
        if (supercritical) return ModFluids.PRESSURIZED_STEAM.getSource();
        if (pressurized) return ModFluids.STEAM.getSource();
        return ModFluids.SPENT_STEAM.getSource();
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel server))
            return;

        boolean supercritical = scTicks > 0 || steam.fluid() == ModFluids.SUPERCRITICAL_STEAM.getSource();
        boolean pressurized = !supercritical && steam.fluid() == ModFluids.PRESSURIZED_STEAM.getSource();
        var outFluid = exhaustFluidFor(supercritical, pressurized);
        int requested = supercritical ? SUPERCRITICAL_BURST_MB
                : pressurized ? PRESSURIZED_DRAIN_PER_TICK : ModConfig.megaTurbineSteamDrainPerTick();
        boolean wasAssembled = assembled;
        int prevStages = stages;
        boolean exhaustMatch = exhaust.amount() == 0 || exhaust.fluid() == outFluid;
        int exhaustRoom = exhaustMatch ? exhaust.space() : 0;
        int probe = scTicks > 0 ? scReserved : Math.min(requested, Math.min(steam.amount(), exhaustRoom));
        // An unfed, stopped machine needs only a slow poll for the inspection display.
        if (probe > 0 || allocatedSu > 0 || layoutFacing == null || server.getGameTime() % 10 == 0) {
            assembled = complete();
            stages = assembled ? countStages() : 1;
        }
        int reserved = 0;
        if (!assembled) {
            scTicks = 0;
            scReserved = 0;
        } else if (supercritical) {
            if (scTicks > 0) {
                scTicks--;
                reserved = scReserved;
                level.blockEntityChanged(worldPosition);
            } else {
                reserved = Math.min(SUPERCRITICAL_BURST_MB, Math.min(steam.amount(), exhaustRoom));
                if (reserved > 0) {
                    steam.consume(reserved);
                    exhaust.credit(outFluid, reserved);
                    scReserved = reserved;
                    scTicks = SUPERCRITICAL_BURST_TICKS - 1;
                    level.blockEntityChanged(worldPosition);
                    dirty = true;
                } else {
                    scReserved = 0;
                }
            }
        } else {
            scTicks = 0;
            scReserved = 0;
            reserved = Math.min(requested, Math.min(steam.amount(), exhaustRoom));
            if (reserved > 0) {
                steam.consume(reserved);
                exhaust.credit(outFluid, reserved);
                level.blockEntityChanged(worldPosition);
                dirty = true;
            }
        }

        // Compound expansion + optional rear turbine stages (+50% SU/stage by default).
        boolean bonus = reserved > 0 && exhaust.amount() < CAPACITY * 3 / 4;
        double baseMax = supercritical ? ModConfig.megaTurbineTier2Su() : ModConfig.megaTurbineMaxSu();
        double stageMult = 1.0 + (stages - 1) * ModConfig.megaTurbineStageBonus();
        double max = ModConfig.clampGeneratorSu(baseMax * stageMult, 524288.0);
        float next = (float) (max * reserved / requested * (bonus ? 1.0 : 0.8));
        float previous = allocatedSu;
        boolean statusChanged = wasAssembled != assembled || closedLoop != bonus || prevStages != stages;
        closedLoop = bonus;
        allocatedSu = next;
        if ((previous > 0) != (next > 0))
            updateGeneratedRotation();
        else if (previous != next && hasNetwork() && getOrCreateNetwork() != null)
            notifyStressCapacityChange(calculateAddedStressCapacity());
        if (previous != next || statusChanged) {
            changed();
            if (next >= (float) max && previous < next)
                PacerMilestones.award(server, worldPosition, "mega_turbine");
        }
        if (dirty && (previous != next || statusChanged || level.getGameTime() % 5 == 0)) {
            dirty = false;
            sendData();
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        super.addToGoggleTooltip(tooltip, sneaking);
        if (!assembled)
            tooltip.add(Component.translatable("modernindustry.pacer.mega.incomplete"));
        else if (exhaust.space() == 0)
            tooltip.add(Component.translatable("modernindustry.tooltip.turbine.status.exhaust_full"));
        else if (steam.amount() == 0)
            tooltip.add(Component.translatable("modernindustry.pacer.mega.dry"));
        tooltip.add(Component.translatable("modernindustry.pacer.mega.steam", steam.amount(), exhaust.amount()));
        tooltip.add(Component.translatable("modernindustry.pacer.mega.output", Math.round(allocatedSu), (int) getGeneratedSpeed()));
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registry, boolean clientPacket) {
        super.write(tag, registry, clientPacket);
        steam.write(tag, "Steam", registry);
        exhaust.write(tag, "Exhaust", registry);
        tag.putFloat("AllocatedSu", allocatedSu);
        tag.putBoolean("Assembled", assembled);
        tag.putBoolean("ClosedLoop", closedLoop);
        tag.putInt("Stages", stages);
        tag.putInt("ScTicks", scTicks);
        tag.putInt("ScReserved", scReserved);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registry, boolean clientPacket) {
        super.read(tag, registry, clientPacket);
        steam.read(tag, "Steam", registry);
        exhaust.read(tag, "Exhaust", registry);
        allocatedSu = (float) ModConfig.clampGeneratorSu(tag.getFloat("AllocatedSu"), 524288);
        assembled = tag.getBoolean("Assembled");
        closedLoop = tag.getBoolean("ClosedLoop");
        stages = Math.clamp(tag.getInt("Stages"), 1, MAX_STAGES);
        scTicks = Math.clamp(tag.getInt("ScTicks"), 0, SUPERCRITICAL_BURST_TICKS - 1);
        scReserved = Math.clamp(tag.getInt("ScReserved"), 0, SUPERCRITICAL_BURST_MB);
        layoutFacing = null;
    }
}
