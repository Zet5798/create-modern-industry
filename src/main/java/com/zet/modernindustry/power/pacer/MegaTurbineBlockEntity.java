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
    public static final int CAPACITY = 16000;
    public static final int RPM = 64;
    private static final int CASING_COUNT = 16;
    private static final int INTERIOR_COUNT = 8;
    private final BlockPos[] casing = new BlockPos[CASING_COUNT];
    private final BlockPos[] interior = new BlockPos[INTERIOR_COUNT];
    private final BlockPos inlet;
    private final BlockPos outlet;
    private final PowerPort steam = new PowerPort(CAPACITY, true,
            IndustrialTurbineBlockEntity::isSteamFuel, this::hasInlet, this::changed);
    private final PowerPort exhaust = new PowerPort(CAPACITY, false,
            stack -> stack.getFluid() == ModFluids.SPENT_STEAM.getSource(), this::hasOutlet, this::changed);
    private Direction layoutFacing;
    private boolean assembled;
    private boolean closedLoop;
    private float allocatedSu;
    private boolean dirty;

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
    public float getAllocatedSu() { return allocatedSu; }
    public int comparator() {
        return Math.clamp((int) Math.ceil(15 * allocatedSu / ModConfig.megaTurbineMaxSu()), 0, 15);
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

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel server))
            return;

        int requested = ModConfig.megaTurbineSteamDrainPerTick();
        int reserved = Math.min(requested, Math.min(steam.amount(), exhaust.space()));
        boolean wasAssembled = assembled;
        // An unfed, stopped machine needs only a slow poll for the inspection display.
        if (reserved > 0 || allocatedSu > 0 || layoutFacing == null || server.getGameTime() % 10 == 0)
            assembled = complete();
        if (!assembled)
            reserved = 0;

        if (reserved > 0) {
            steam.consume(reserved);
            exhaust.credit(ModFluids.SPENT_STEAM.getSource(), reserved);
            level.blockEntityChanged(worldPosition);
            dirty = true;
        }

        // At design flow, 80% nominal × 1.25 under low backpressure reaches
        // exactly the configured maximum. Partial flow reduces SU at fixed RPM.
        boolean bonus = reserved > 0 && exhaust.amount() < CAPACITY * 3 / 4;
        double max = ModConfig.megaTurbineMaxSu();
        float next = (float) (max * reserved / requested * (bonus ? 1.0 : 0.8));
        float previous = allocatedSu;
        boolean statusChanged = wasAssembled != assembled || closedLoop != bonus;
        closedLoop = bonus;
        allocatedSu = next;
        if ((previous > 0) != (next > 0))
            updateGeneratedRotation();
        else if (previous != next && hasNetwork() && getOrCreateNetwork() != null)
            notifyStressCapacityChange(calculateAddedStressCapacity());
        if (previous != next || statusChanged) {
            changed();
            if (next == (float) max && previous < next)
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
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registry, boolean clientPacket) {
        super.read(tag, registry, clientPacket);
        steam.read(tag, "Steam", registry);
        exhaust.read(tag, "Exhaust", registry);
        allocatedSu = (float) ModConfig.clampGeneratorSu(tag.getFloat("AllocatedSu"), 262144);
        assembled = tag.getBoolean("Assembled");
        closedLoop = tag.getBoolean("ClosedLoop");
        layoutFacing = null;
    }
}
