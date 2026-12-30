package com.zet.modernindustry.power.pacer;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.PacerBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Multiblock Flash Heat Exchanger controller/satellite (up to 6 blocks, {@code 3x2x1} span).
 *
 * <p>Every block exposes identical port directions forwarded to the controller so parallel
 * Create pumps can scale throughput without a shared pipe bottleneck. Output fluid mode is
 * selected with an empty hand while drained ({@link OutputMode}) so a single pipe never switches fluids mid-run, and
 * pauses cleanly when cavity heat drops below the mode's tier threshold.</p>
 */
public final class FlashExchangerBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    public static final int BASE_CAPACITY = 32_000;
    public static final int MAX_POOL = 6;
    public static final int SALT_BATCH = 100;
    private static final int BATCH_COST = 20 * SALT_BATCH;

    public enum OutputMode {
        SUPERCRITICAL_STEAM(20, 75, "supercritical"),
        PRESSURIZED_STEAM(4, 35, "pressurized"),
        STEAM(1, 1, "steam");

        public final int ratio;
        public final int minHeatPercent;
        public final String key;

        OutputMode(int ratio, int minHeatPercent, String key) {
            this.ratio = ratio;
            this.minHeatPercent = minHeatPercent;
            this.key = key;
        }

        public OutputMode next() {
            OutputMode[] v = values();
            return v[(ordinal() + 1) % v.length];
        }
    }

    private BlockPos controllerPos;
    private int poolSize = 1;
    private boolean poolDirty = true;

    private final PowerPort hot = new PowerPort(BASE_CAPACITY * MAX_POOL, true,
            FlashExchangerBlockEntity::isHotSalt, this::connected, this::changed, this::poolCap);
    private final PowerPort water = new PowerPort(BASE_CAPACITY * MAX_POOL, true,
            s -> s.getFluid() == Fluids.WATER, this::connected, this::changed, this::poolCap);
    private final PowerPort cold = new PowerPort(BASE_CAPACITY * MAX_POOL, false,
            s -> s.getFluid() == ModFluids.MOLTEN_SALT.getSource(), this::connected, this::changed, this::poolCap);
    private final PowerPort steam = new PowerPort(BASE_CAPACITY * MAX_POOL, false,
            this::acceptsOutput, this::connected, this::changed, this::poolCap);

    private OutputMode outputMode = OutputMode.SUPERCRITICAL_STEAM;
    private int outCarry;
    private BlockPos owner;
    private int steamRate;
    private int work;
    private boolean modeSelected;
    private boolean unavailable;
    // Display Link and Goggles report a real trailing second, including blocked ticks.
    private final int[] steamHistory = new int[20];
    private int sampleIndex;
    private boolean pausedThreshold;
    private boolean dirty;
    private int lastComparator = -1;

    public FlashExchangerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        controllerPos = pos;
    }

    @Override public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public static boolean isHotSalt(FluidStack s) {
        return !s.isEmpty() && (s.getFluid() == ModFluids.SUPERHEATED_MOLTEN_SALT.getSource()
                || s.getFluid() == ModFluids.CRITICAL_MOLTEN_SALT.getSource());
    }

    private boolean connected() { return !isRemoved() && isController(); }

    private boolean acceptsOutput(FluidStack s) {
        return s.getFluid() == outputFluid();
    }

    private Fluid outputFluid() {
        return switch (outputMode) {
            case SUPERCRITICAL_STEAM -> ModFluids.SUPERCRITICAL_STEAM.getSource();
            case PRESSURIZED_STEAM -> ModFluids.PRESSURIZED_STEAM.getSource();
            case STEAM -> ModFluids.STEAM.getSource();
        };
    }

    /** Immutable position for the client mesh. Never resolve a controller from a render thread. */
    public BlockPos bankPosition() { return controllerPos; }

    public boolean isController() {
        return controllerPos == null || controllerPos.equals(worldPosition);
    }

    @Nullable
    private FlashExchangerBlockEntity resolveController() {
        FlashExchangerBlockEntity cur = this;
        for (int hops = 0; hops < MAX_POOL; hops++) {
            if (cur.isController()) return cur;
            if (level == null || !level.isLoaded(cur.controllerPos)) return null;
            if (!(level.getBlockEntity(cur.controllerPos) instanceof FlashExchangerBlockEntity next) || next.isRemoved())
                return null;
            if (next == cur) return cur;
            cur = next;
        }
        return null;
    }

    public FlashExchangerBlockEntity controller() {
        var resolved = resolveController();
        return resolved != null ? resolved : this;
    }

    public int getPoolSize() { return controller().poolSize; }
    public OutputMode getOutputMode() { return controller().outputMode; }
    public int getHotAmount() { return controller().hot.amount(); }
    public int getWaterAmount() { return controller().water.amount(); }
    public int getColdAmount() { return controller().cold.amount(); }
    public int getSteamAmount() { return controller().steam.amount(); }
    public int getSteamRate() { return controller().steamRate; }

    private void resetMeter() {
        Arrays.fill(steamHistory, 0);
        steamRate = sampleIndex = 0;
    }
    public boolean isPausedThreshold() { return controller().pausedThreshold; }
    public boolean isUnavailable() { return controller().unavailable; }
    public boolean isControllerLoaded() { return resolveController() != null; }
    public int getTankCapacity() { return controller().poolCap(); }
    public int comparator() { return controller().steam.comparator(); }

    void link(BlockPos console) {
        var c = resolveController();
        if (c == null || console.equals(c.owner)) return;
        c.owner = console;
        c.setChanged();
    }

    void onPoolChanged() {
        if (level == null || level.isClientSide) return;
        recomputePool();
    }

    void onRemovedFromPool() {
        if (level == null || level.isClientSide) return;
        // Only partition this bank. Give the first surviving component the broken
        // controller's inventory once, and retain the mode on both sides of a split.
        var old = resolveController();
        if (old == null) return;
        Set<BlockPos> visited = new LinkedHashSet<>();
        for (Direction side : Direction.values()) {
            BlockPos n = worldPosition.relative(side);
            if (visited.contains(n) || !level.isLoaded(n)
                    || !(level.getBlockEntity(n) instanceof FlashExchangerBlockEntity be)
                    || !be.controllerPos.equals(old.worldPosition)) continue;
            var part = be.members(worldPosition);
            visited.addAll(part);
            be.form(part, old, old == this);
        }
    }

    private static void transfer(PowerPort src, PowerPort dst) {
        int move = src.amount();
        if (move == 0 || src == dst || move > dst.space()
                || dst.amount() > 0 && dst.fluid() != src.fluid()) return;
        dst.creditInternal(src.fluid(), move);
        src.drainInternal(move);
    }

    private Set<BlockPos> members(@Nullable BlockPos excluded) {
        Set<BlockPos> found = new LinkedHashSet<>();
        var queue = new ArrayDeque<BlockPos>();
        queue.add(worldPosition);
        found.add(worldPosition);
        while (!queue.isEmpty() && found.size() < MAX_POOL) {
            BlockPos cur = queue.removeFirst();
            for (Direction side : Direction.values()) {
                BlockPos next = cur.relative(side);
                if (next.equals(excluded) || found.contains(next) || !level.isLoaded(next)) continue;
                if (level.getBlockEntity(next) instanceof FlashExchangerBlockEntity be
                        && !be.isRemoved() && controllerPos.equals(be.controllerPos)) {
                    queue.add(next);
                    found.add(next);
                    if (found.size() == MAX_POOL) break;
                }
            }
        }
        return found;
    }

    private static boolean fits(Set<BlockPos> group) {
        if (group.size() > MAX_POOL) return false;
        int[] spans = new int[3];
        for (Direction.Axis axis : Direction.Axis.values()) {
            var range = group.stream().mapToInt(p -> p.get(axis)).summaryStatistics();
            spans[axis.ordinal()] = range.getMax() - range.getMin() + 1;
        }
        Arrays.sort(spans);
        return spans[0] == 1 && spans[1] <= 2 && spans[2] <= 3;
    }

    private boolean hasMode() {
        return modeSelected || outputMode != OutputMode.SUPERCRITICAL_STEAM || steam.amount() > 0 || outCarry > 0;
    }

    // Never splice a fraction of a neighbouring bank into this one. Conflicting
    // locked outputs, salt types and plant links must stay independent.
    private boolean compatible(Set<BlockPos> group) {
        OutputMode mode = null;
        Fluid salt = null;
        BlockPos plant = null;
        int totalHot = 0, totalCold = 0, totalSteam = 0, totalWater = 0;
        for (BlockPos pos : group) {
            if (!(level.getBlockEntity(pos) instanceof FlashExchangerBlockEntity be)) return false;
            if (be.hasMode()) {
                if (mode != null && mode != be.outputMode) return false;
                mode = be.outputMode;
            }
            if (be.hot.amount() > 0) {
                if (salt != null && salt != be.hot.fluid()) return false;
                salt = be.hot.fluid();
            }
            if (be.owner != null) {
                if (plant != null && !plant.equals(be.owner)) return false;
                plant = be.owner;
            }
            totalHot += be.hot.amount();
            totalCold += be.cold.amount();
            totalSteam += be.steam.amount();
            totalWater += be.water.amount();
        }
        int limit = BASE_CAPACITY * MAX_POOL;
        return Math.max(Math.max(totalHot, totalCold), Math.max(totalSteam, totalWater)) <= limit;
    }

    // A schematic writes the block state before applying its tag. This can leave
    // a transient pool count on an earlier neighbour. Trust actual membership
    // only if all chunks that could contain a missing tube are available.
    private boolean complete(Set<BlockPos> group) {
        if (group.size() >= poolSize) return true;
        for (int x : new int[]{-2, 2})
            for (int z : new int[]{-2, 2})
                if (!level.isLoaded(worldPosition.offset(x, 0, z))) return false;
        return true;
    }

    private void recomputePool() {
        if (level == null) return;
        var found = members(null);
        var parent = resolveController();
        if (parent == null || !parent.complete(found)) return;
        var queue = new ArrayDeque<>(found);
        while (!queue.isEmpty() && found.size() < MAX_POOL) {
            BlockPos cur = queue.removeFirst();
            for (Direction side : Direction.values()) {
                BlockPos n = cur.relative(side);
                if (found.contains(n) || !level.isLoaded(n)
                        || !(level.getBlockEntity(n) instanceof FlashExchangerBlockEntity be) || be.isRemoved()) continue;
                var other = be.resolveController();
                if (other == null) continue;
                var additions = be.members(null);
                if (!other.complete(additions)) continue;
                var combined = new LinkedHashSet<>(found);
                combined.addAll(additions);
                if (!fits(combined) || !compatible(combined)) continue;
                queue.addAll(additions);
                found = combined;
            }
        }
        form(found, null, false);
    }

    private void form(Set<BlockPos> found, @Nullable FlashExchangerBlockEntity old, boolean donate) {
        BlockPos root = found.stream().min(Comparator.<BlockPos>comparingInt(BlockPos::getY)
                .thenComparingInt(BlockPos::getX).thenComparingInt(BlockPos::getZ)).orElseThrow();
        if (!(level.getBlockEntity(root) instanceof FlashExchangerBlockEntity target)) return;
        if (old != null) {
            target.outputMode = old.outputMode;
            target.modeSelected = old.modeSelected;
            target.owner = old.owner;
        }
        Set<FlashExchangerBlockEntity> sources = new LinkedHashSet<>();
        if (donate && old != null) sources.add(old);
        for (BlockPos pos : found)
            if (level.getBlockEntity(pos) instanceof FlashExchangerBlockEntity be) sources.add(be);
        for (var src : sources) {
            if (src == target) continue;
            if (src.hasMode()) target.outputMode = src.outputMode;
            target.modeSelected |= src.modeSelected;
            if (src.owner != null) target.owner = src.owner;
            target.outCarry += src.outCarry;
            target.work += src.work;
            transfer(src.hot, target.hot);
            transfer(src.water, target.water);
            transfer(src.cold, target.cold);
            transfer(src.steam, target.steam);
            src.outCarry = src.work = 0;
            src.resetMeter();
        }
        for (BlockPos pos : found) {
            if (!(level.getBlockEntity(pos) instanceof FlashExchangerBlockEntity be)) continue;
            be.controllerPos = root;
            be.poolSize = pos.equals(root) ? found.size() : 1;
            if (be != target) {
                be.owner = null;
                be.outputMode = OutputMode.SUPERCRITICAL_STEAM;
                be.modeSelected = false;
            }
            be.poolDirty = false;
            level.invalidateCapabilities(pos);
            level.updateNeighborsAt(pos, be.getBlockState().getBlock());
            be.changed();
            be.sendData();
        }
    }

    private PacerConsoleBlockEntity console() {
        return owner != null && level != null && level.isLoaded(owner)
                && level.getBlockEntity(owner) instanceof PacerConsoleBlockEntity c ? c : null;
    }

    public InteractionResult toggleOutputMode(Player player) {
        if (!(level instanceof ServerLevel)) return InteractionResult.SUCCESS;
        if (!player.mayBuild() || player.isSpectator()) return InteractionResult.PASS;
        var c = resolveController();
        if (c == null) return InteractionResult.PASS;
        if (c.steam.amount() > 0) {
            player.displayClientMessage(Component.translatable("modernindustry.pacer.hx.drain_first"), true);
            return InteractionResult.CONSUME;
        }
        c.outputMode = c.outputMode.next();
        c.outCarry = 0;
        c.resetMeter();
        c.work = 0;
        c.modeSelected = true;
        c.pausedThreshold = false;
        c.unavailable = false;
        for (BlockPos p : c.members(null)) {
            level.invalidateCapabilities(p);
            if (level.isLoaded(p)) level.updateNeighborsAt(p, level.getBlockState(p).getBlock());
        }
        c.changed();
        c.sendData();
        player.displayClientMessage(Component.translatable("modernindustry.pacer.flash.mode." + c.outputMode.key), true);
        return InteractionResult.CONSUME;
    }

    private void changed() {
        dirty = true;
        setChanged();
    }

    @Nullable
    public IFluidHandler getFluidHandler(@Nullable Direction side) {
        if (side == null) return null;
        var c = resolveController();
        if (c == null) return null;
        Direction front = getBlockState().getValue(FlashExchangerBlock.FACING);
        if (side == front || side == Direction.UP) return c.steam;
        if (side == front.getOpposite()) return c.hot;
        return side == Direction.DOWN ? c.cold : c.water;
    }

    private int poolCap() {
        return BASE_CAPACITY * Math.clamp(poolSize, 1, MAX_POOL);
    }

    private boolean canExchange(int outAmount) {
        int cap = poolCap();
        boolean outputMatch = steam.amount() == 0 || steam.fluid() == outputFluid();
        return outputMatch && outAmount > 0
                && hot.amount() >= SALT_BATCH
                && water.amount() >= outAmount
                && cold.amount() + SALT_BATCH <= cap
                && steam.amount() + outAmount <= cap;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) return;
        if (poolDirty) {
            poolDirty = false;
            recomputePool();
        }
        if (!isController()) return;

        boolean critical = hot.fluid() == ModFluids.CRITICAL_MOLTEN_SALT.getSource();
        var con = hot.amount() >= SALT_BATCH ? console() : null;
        boolean missing = !critical && hot.amount() >= SALT_BATCH && owner != null && con == null;
        boolean pause = missing || (!critical && con != null && con.heatPercent() < outputMode.minHeatPercent);
        int rate = ModConfig.pacerFlashExchangerSaltPerBlockPerSec() * poolSize;
        int base = ModConfig.pacerExchangerBaseSteamPerHundred();
        int produced = 0;
        // Spend exactly 20 ticks of mB/s credit per mB. Recheck all four tanks
        // and the shared depth bonus before each batch, even within a single tick.
        if (!pause && hot.amount() >= SALT_BATCH) {
            work += rate;
            while (work >= BATCH_COST) {
                int eq = base + (con == null ? 0 : con.extraSteam(worldPosition, false));
                if (critical) eq = (3 * eq + 1) / 2;
                int out = (eq + outCarry) / outputMode.ratio;
                if (!canExchange(out)) {
                    work = 0;
                    break;
                }
                if (con != null) con.extraSteam(worldPosition, true);
                hot.consume(SALT_BATCH);
                water.consume(out);
                cold.credit(ModFluids.MOLTEN_SALT.getSource(), SALT_BATCH);
                steam.credit(outputFluid(), out);
                outCarry = (eq + outCarry) % outputMode.ratio;
                produced += out;
                work -= BATCH_COST;
            }
            level.blockEntityChanged(worldPosition);
        }
        int expired = steamHistory[sampleIndex];
        steamHistory[sampleIndex] = produced;
        sampleIndex = (sampleIndex + 1) % steamHistory.length;
        steamRate += produced - expired;
        if (pause != pausedThreshold || missing != unavailable || expired != produced || produced > 0) {
            pausedThreshold = pause;
            unavailable = missing;
            changed();
        }
        // setChanged notifies comparators at the root. Satellites have no tank
        // changes of their own, so notify those only when the signal crosses a step.
        if (dirty && lastComparator != steam.comparator()) {
            lastComparator = steam.comparator();
            if (poolSize > 1)
                for (BlockPos member : members(null))
                    if (!member.equals(worldPosition))
                        level.updateNeighbourForOutputSignal(member, getBlockState().getBlock());
        }
        if (dirty && level.getGameTime() % 5 == 0) {
            dirty = false;
            sendData();
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        var c = resolveController();
        if (c == null) {
            tooltip.add(Component.translatable("modernindustry.pacer.unloaded"));
            return true;
        }
        tooltip.add(Component.translatable("modernindustry.pacer.flash.mode." + c.outputMode.key));
        tooltip.add(Component.translatable("modernindustry.pacer.flash.pool", c.poolSize, c.steamRate));
        tooltip.add(Component.translatable("modernindustry.pacer.hx.salt", c.hot.amount(), c.cold.amount()));
        tooltip.add(Component.translatable("modernindustry.pacer.hx.water", c.water.amount(), c.steam.amount()));
        if (c.unavailable)
            tooltip.add(Component.translatable("modernindustry.pacer.flash.unavailable"));
        else if (c.pausedThreshold)
            tooltip.add(Component.translatable("modernindustry.pacer.flash.threshold", c.outputMode.minHeatPercent));
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registry, boolean clientPacket) {
        super.write(tag, registry, clientPacket);
        if (controllerPos != null) tag.putLong("Controller", controllerPos.asLong());
        tag.putInt("PoolSize", poolSize);
        hot.write(tag, "Hot", registry);
        water.write(tag, "Water", registry);
        cold.write(tag, "Cold", registry);
        steam.write(tag, "Steam", registry);
        tag.putString("OutputMode", outputMode.name());
        tag.putInt("OutCarry", outCarry);
        if (owner != null) tag.putLong("Owner", owner.asLong());
        if (clientPacket) tag.putInt("SteamRate", steamRate);
        tag.putInt("Work", work);
        tag.putBoolean("ModeSelected", modeSelected);
        tag.putBoolean("Unavailable", unavailable);
        tag.putBoolean("PausedThreshold", pausedThreshold);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registry, boolean clientPacket) {
        super.read(tag, registry, clientPacket);
        controllerPos = tag.contains("Controller") ? BlockPos.of(tag.getLong("Controller")) : worldPosition;
        poolSize = tag.contains("Controller") ? Math.clamp(tag.getInt("PoolSize"), 1, MAX_POOL) : 1;
        hot.read(tag, "Hot", registry);
        water.read(tag, "Water", registry);
        cold.read(tag, "Cold", registry);
        // Restore OutputMode BEFORE steam.read so PowerPort.read does not wipe PRESSURIZED/STEAM contents.
        try {
            outputMode = tag.contains("OutputMode")
                    ? OutputMode.valueOf(tag.getString("OutputMode"))
                    : OutputMode.SUPERCRITICAL_STEAM;
        } catch (IllegalArgumentException ignored) {
            outputMode = OutputMode.SUPERCRITICAL_STEAM;
        }
        steam.read(tag, "Steam", registry);
        outCarry = Math.clamp(tag.getInt("OutCarry"), 0, 19 * MAX_POOL);
        owner = tag.contains("Owner") ? BlockPos.of(tag.getLong("Owner")) : null;
        if (clientPacket) steamRate = Math.clamp(tag.getInt("SteamRate"), 0, 100_000);
        else resetMeter();
        work = Math.clamp(tag.getInt("Work"), 0, BATCH_COST * MAX_POOL - 1);
        modeSelected = tag.getBoolean("ModeSelected");
        unavailable = tag.getBoolean("Unavailable");
        pausedThreshold = tag.getBoolean("PausedThreshold");
        // Schematic/template pastes omit absolute Controller coordinates; re-form pool on first tick.
        poolDirty = !clientPacket && !tag.contains("Controller");
    }
}
