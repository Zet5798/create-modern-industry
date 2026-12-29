package com.zet.modernindustry.power.pacer;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchObservable;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.power.pacer.CavityValidator.Backing;
import com.zet.modernindustry.power.pacer.CavityValidator.Bounds;
import com.zet.modernindustry.power.pacer.CavityValidator.Scan;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.ModTags;
import com.zet.modernindustry.registry.PacerBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * The only owner of the cavity's inventory, pressure, two salt reservoirs and cycle.
 * The charge is removed into escrow and cold salt stays locked in the intake-only
 * reservoir. Advancing the completion ID and exchanging the fluids is one BE mutation.
 */
public class PacerConsoleBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation, ThresholdSwitchObservable {
    public static final int SALT_CAPACITY = 128_000;
    public static final int GAS_CAPACITY = 4_000;
    private static final String PREFIX = "modernindustry.pacer.";

    public enum Mode { STANDBY, ASSISTED, MANUAL_CREATE }

    public enum Phase {
        INVALID, IDLE, SPRAYING, VALVES_CLOSING, DROPPING, DETONATING, HOLDING_VALVES, VENTING, COOLDOWN
    }

    private Phase phase = Phase.INVALID;
    private int remaining, interval;
    private Bounds bounds, lastShell;
    private List<BlockPos> nozzles = List.of();
    private Backing backing = Backing.NONE;
    private String issue = "dimensions";
    private BlockPos problem;
    private boolean formed, paused;
    private ContainmentDome dome;
    private double efficiency = 1;
    private int domePressure;
    private int domeAir, domeLimit, domeSpanX, domeSpanY, domeSpanZ;
    // Extra water that may be boiled by heat from paid pulses. Shared by parallel banks.
    private int heatBudget;
    private Bounds legacyShell;
    private boolean legacyRecovery;
    private final RecoveryPort recovery = new RecoveryPort(this);

    public int depth() { return bounds == null ? 0 : wellhead().getY() - bounds.max().getY(); }
    public double efficiency() { return efficiency; }
    public int domePressure() { return domePressure; }
    public BlockPos problemPosition() { return problem; }
    public boolean recovering() {
        return legacyRecovery && !isRemoved() && phase == Phase.INVALID && !formed && !paused;
    }
    RecoveryPort recovery() { return recovery; }
    void recovered(int tank, int amount) {
        if (tank == 0) cold -= amount;
        if (tank == 1) hot -= amount;
        if (tank == 2) pressure -= amount;
        changed();
    }

    BlockPos wellhead() { return worldPosition.relative(front().getOpposite()); }
    private BlockPos breech() { return wellhead().above(); }
    private BlockPos valve() { return wellhead().relative(front().getOpposite()); }
    BlockPos sump() { return bounds.sump(); }

    int extraSteam(BlockPos exchanger, boolean execute) {
        if (!operational() || dome == null || !dome.exchangers().contains(exchanger)) return 0;
        int amount = Math.min(heatBudget, (int) Math.round(HeatExchangerBlockEntity.WATER_BATCH * (efficiency - 1)));
        if (execute && amount > 0) {
            heatBudget -= amount;
            setChanged();
        }
        return amount;
    }
    private int cold, hot, pressure;
    private ItemStack charges = ItemStack.EMPTY;
    private Mode mode = Mode.STANDBY;
    // Keep an item in the magazine until the irreversible release. Older saves paid at spray start.
    private boolean pendingCharge, requiresDrive;
    private boolean lastCommand, sampleCommand = true;
    private Boolean lastCloseRequest;
    private int lastComparator = -1;
    private float reverseTravel;
    private long cycle, completed;
    private int reserved;
    private boolean high, dry, overpressure;
    private int armed;
    private boolean powered;
    private int scanIn;
    private boolean dirtyDisplay;

    public PacerConsoleBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        problem = pos;
    }

    @Override public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public Phase phase() { return phase; }
    public boolean isFormed() { return formed && !paused; }
    public boolean isPulsing() { return phase != Phase.IDLE && phase != Phase.INVALID && phase != Phase.COOLDOWN; }
    public int coldSalt() { return cold; }
    public int hotSalt() { return hot; }
    public int gas() { return pressure; }
    public int chargeCount() { return charges.getCount(); }
    public int ticksRemaining() { return Math.max(interval, remaining); }
    public boolean highYield() { return high; }
    public Backing backing() { return backing; }
    public Mode mode() { return mode; }
    public boolean automatic() { return mode == Mode.ASSISTED; }
    public boolean manual() { return mode == Mode.MANUAL_CREATE; }
    public Component modeLabel() { return text(manual() ? "manual" : automatic() ? "auto" : "standby"); }

    private PacerValveDrive drive() { return PacerValveDrive.inspect(level, bounds == null ? null : valve()); }

    public Component driveLabel() {
        var valve = drive();
        return !valve.present() && !manual() && !requiresDrive ? text("internal") : valve.description();
    }

    public boolean shouldCloseValve() {
        return switch (phase) {
            case VALVES_CLOSING, DROPPING, DETONATING, HOLDING_VALVES -> true;
            default -> false;
        };
    }

    private void updateOutputs(ServerLevel server) {
        boolean close = shouldCloseValve();
        if (lastCloseRequest == null || close != lastCloseRequest) {
            lastCloseRequest = close;
            server.updateNeighborsAt(worldPosition, getBlockState().getBlock());
            BlockPos outer = worldPosition.relative(front());
            if (server.isLoaded(outer) && server.getBlockEntity(outer) instanceof GasScrubberBlockEntity scrubber
                    && scrubber.console() == this)
                server.updateNeighborsAt(outer, scrubber.getBlockState().getBlock());
        }
        int output = comparator();
        if (lastComparator != output) {
            lastComparator = output;
            server.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }
    public boolean armed() { return armed > 0; }

    public int batchSize() {
        return reserved != 0 ? reserved : bounds == null ? 0
                : bounds.batch(backing, charges.is(ModItems.HIGH_YIELD_FUSION_CAPSULE.get()));
    }

    private int gasBatch() {
        return (reserved == 0 ? charges.is(ModItems.HIGH_YIELD_FUSION_CAPSULE.get()) : high) ? 500 : 250;
    }

    private Direction front() { return getBlockState().getValue(PacerConsoleBlock.FACING); }

    boolean owns(BlockPos p) {
        return bounds != null && (p.equals(breech()) || p.equals(bounds.sump())
                || p.equals(valve()) || nozzles.contains(p));
    }

    boolean ownsWellhead(BlockPos p) {
        return bounds != null && wellhead().equals(p);
    }

    boolean operational() {
        return !isRemoved() && isFormed() && bounds != null && level != null && bounds.loaded(level)
                && dome != null && dome.loaded(level);
    }

    private void changed() {
        setChanged();
        dirtyDisplay = true;
    }

    private void sync() {
        dirtyDisplay = false;
        notifyUpdate();
        if (level instanceof ServerLevel server && !isRemoved()) updateOutputs(server);
    }

    int fillSalt(int amount, boolean execute) {
        if (!operational()) return 0;
        int filled = Math.clamp(amount, 0, SALT_CAPACITY - cold);
        if (execute && filled > 0) {
            cold += filled;
            changed();
        }
        return filled;
    }

    boolean outletOpen() {
        return operational() && formed && (phase == Phase.IDLE || phase == Phase.COOLDOWN
                || phase == Phase.SPRAYING || phase == Phase.VENTING && remaining <= 10 && (!requiresDrive || drive().open()));
    }

    int takeSalt(int amount, boolean execute) {
        if (!outletOpen()) return 0;
        int drained = Math.clamp(amount, 0, hot);
        if (execute && drained > 0) {
            hot -= drained;
            changed();
        }
        return drained;
    }

    GasScrubberBlockEntity scrubber() {
        var pos = worldPosition.relative(front());
        return operational() && level.isLoaded(pos) && level.getBlockEntity(pos) instanceof GasScrubberBlockEntity be
                && !be.isRemoved() && be.console() == this ? be : null;
    }

    /** Pressure is not a generic fluid port. Only the adjacent, powered scrubber can recover it. */
    public int recoverGas(BlockPos scrubber, int requested) {
        if (pressure + domePressure <= 0 || requested <= 0 || !(level instanceof ServerLevel) || !operational()
                || !worldPosition.relative(front()).equals(scrubber) || !level.isLoaded(scrubber)
                || !(level.getBlockEntity(scrubber) instanceof GasScrubberBlockEntity be)
                || be.getBlockState().getValue(GasScrubberBlock.FACING) != front().getOpposite()
                || be.getSpeed() == 0) return 0;
        // The scrubber clears the primary circuit first, then the dome atmosphere.
        int extracted = Math.min(requested, pressure);
        pressure -= extracted;
        int captured = Math.min(requested - extracted, domePressure);
        domePressure -= captured;
        changed();
        return extracted + captured;
    }

    ItemStack charges() { return charges.copy(); }

    ItemStack insertCharge(ItemStack stack, boolean simulate) {
        if (!operational() || !stack.is(ModTags.PACER_CHARGES)
                || !charges.isEmpty() && !ItemStack.isSameItemSameComponents(charges, stack))
            return stack;
        int accepted = Math.min(stack.getCount(), Math.min(16, stack.getMaxStackSize()) - charges.getCount());
        if (accepted <= 0) return stack;
        if (!simulate) {
            charges = stack.copyWithCount(charges.getCount() + accepted);
            changed();
        }
        return stack.copyWithCount(stack.getCount() - accepted);
    }

    ItemStack extractCharge(int amount, boolean simulate) {
        if (!operational() || amount <= 0 || charges.isEmpty()) return ItemStack.EMPTY;
        int available = charges.getCount() - (pendingCharge ? 1 : 0);
        if (available <= 0) return ItemStack.EMPTY;
        ItemStack result = charges.copyWithCount(Math.min(available, amount));
        if (!simulate) {
            charges.shrink(result.getCount());
            changed();
        }
        return result;
    }

    private boolean hasCharge() { return !charges.isEmpty() && charges.is(ModTags.PACER_CHARGES); }

    private boolean ready() {
        if (!isFormed() || !hasCharge() || phase != Phase.IDLE) return false;
        int amount = batchSize();
        var outlet = drive();
        if ((manual() || outlet.present()) && !outlet.open()) return false;
        return cold >= amount && hot <= amount / 4 && amount <= SALT_CAPACITY - hot
                && gasBatch() <= GAS_CAPACITY - pressure;
    }

    public int comparator() {
        if (!isFormed()) return 0;
        if (ready()) return 15;
        if (hot > 0) return 1 + (int) Math.ceil(13.0 * hot / SALT_CAPACITY);
        return isPulsing() ? 1 : 0;
    }

    public Component status() {
        if (paused) return text("unloaded");
        if (armed()) return text("armed");
        if (!issue.isEmpty()) {
            if ("dome_too_large".equals(issue)) {
                int max = domeLimit > 0 ? domeLimit : ModConfig.pacerDomeMaxVolume();
                int side = (int) Math.cbrt(max);
                return text(issue, max, domeSpanX, domeSpanY, domeSpanZ, side);
            }
            return text(issue, problem.toShortString());
        }
        if (requiresDrive && phase == Phase.VENTING && !drive().open()) return text("reopen");
        if (phase == Phase.VALVES_CLOSING && remaining == 0) {
            if (requiresDrive && !sealConfirmed()) return text("reverse");
            if (manual()) return text("release");
        }
        if (phase != Phase.IDLE) return text(phase.name().toLowerCase(Locale.ROOT), remaining);
        if (!hasCharge()) return text("charge");
        int amount = batchSize();
        if (amount > SALT_CAPACITY) return text("oversize", amount, SALT_CAPACITY);
        if (cold < amount) return text("cold", amount - cold);
        if (gasBatch() > GAS_CAPACITY - pressure) return text("pressure", gasBatch() + pressure - GAS_CAPACITY);
        if (amount + hot > SALT_CAPACITY) return text("hot", amount + hot - SALT_CAPACITY);
        if (hot > amount / 4) return text("demand", hot - amount / 4);
        var outlet = drive();
        if ((manual() || outlet.present()) && !outlet.open()) return text("reopen");
        return text(manual() ? "spray_request" : automatic() ? "ready" : "standby");
    }

    public MutableComponent riserLabel() {
        if (!isFormed()) return text("riser_unknown");
        return text("riser", depth(), String.format(Locale.ROOT, "%.3f", efficiency));
    }

    public MutableComponent domeLabel() {
        if (isFormed()) {
            int max = domeLimit > 0 ? domeLimit : ModConfig.pacerDomeMaxVolume();
            return text("dome_sealed", domePressure, GAS_CAPACITY, domeAir, max);
        }
        String key = !paused && "dome_leak".equals(issue) ? "dome_open" : "dome_unknown";
        return text(key, domePressure, GAS_CAPACITY);
    }

    private static MutableComponent text(String key, Object... args) {
        return Component.translatable(PREFIX + key, args);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        tooltip.add(modeLabel());
        if (mode != Mode.STANDBY || !ready()) tooltip.add(status());
        if (manual() || requiresDrive || drive().present()) tooltip.add(driveLabel());
        tooltip.add(domeLabel());
        if (bounds != null) {
            tooltip.add(riserLabel());
            tooltip.add(text("size", bounds.width(), bounds.height(), bounds.depth(),
                    text(backing.name().toLowerCase(Locale.ROOT))));
            tooltip.add(text("salt", cold, hot, SALT_CAPACITY));
            tooltip.add(text("buffer", pressure, GAS_CAPACITY, chargeCount()));
            tooltip.add(text("batch", batchSize(), gasBatch(), ticksRemaining()));
        }
        if (recovering() && (!charges.isEmpty() || cold + hot + pressure > 0)) {
            tooltip.add(text("recovery", chargeCount(), cold, hot, pressure));
        } else tooltip.add(text("controls"));
        return true;
    }

    @Override public int getMinValue() { return 0; }
    @Override public int getMaxValue() { return GAS_CAPACITY; }
    @Override public int getCurrentValue() { return pressure; }
    @Override public MutableComponent format(int value) { return Component.literal(value + " mB"); }

    boolean safeToEdit() {
        return mode == Mode.STANDBY && !armed() && !isPulsing() && !paused && reserved == 0
                && (bounds == null || bounds.loaded(level));
    }

    InteractionResult wrench(UseOnContext context) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        Player player = context.getPlayer();
        if (player == null || !player.mayBuild() || player.isSpectator() || isPulsing() || armed() || paused)
            return PacerWrenchable.locked(context);
        if (player instanceof FakePlayer) return interact(player);
        mode = switch (mode) {
            case STANDBY -> Mode.ASSISTED;
            case ASSISTED -> Mode.MANUAL_CREATE;
            case MANUAL_CREATE -> Mode.STANDBY;
        };
        sampleCommand = true;
        sync();
        player.displayClientMessage(modeLabel(), true);
        IWrenchable.playRotateSound(level, context.getClickedPos());
        return InteractionResult.CONSUME;
    }

    public InteractionResult interact(Player player) {
        if (!(level instanceof ServerLevel)) return InteractionResult.SUCCESS;
        if (!player.mayBuild() || player.isSpectator()) return InteractionResult.PASS;
        if (recovering() && !charges.isEmpty() && !(player instanceof FakePlayer) && !player.isShiftKeyDown()) {
            player.getInventory().placeItemBackInInventory(charges.copy());
            charges = ItemStack.EMPTY;
            sync();
            return InteractionResult.CONSUME;
        }
        if (player.isShiftKeyDown()) {
            if (player instanceof FakePlayer || !player.hasPermissions(2)) {
                player.displayClientMessage(text("permission"), true);
                return InteractionResult.CONSUME;
            }
            if (armed()) {
                armed = 0;
            } else if (mode != Mode.STANDBY || isPulsing() || interval > 0 || !operational() || !hasCharge()) {
                player.displayClientMessage(text("arm_requirements"), true);
                return InteractionResult.CONSUME;
            } else {
                powered = signal();
                armed = 200;
            }
        } else {
            armed = 0;
            if (pendingCharge) cancelPending();
            else mode = mode == Mode.STANDBY && !isPulsing() ? Mode.ASSISTED : Mode.STANDBY;
            sampleCommand = true;
        }
        player.displayClientMessage(armed() ? text("armed") : modeLabel(), true);
        sync();
        return InteractionResult.CONSUME;
    }

    private void cancelPending() {
        mode = Mode.STANDBY;
        requiresDrive = pendingCharge = high = false;
        remaining = interval = reserved = 0;
        reverseTravel = 0;
        if (bounds != null) {
            var valve = port(valve());
            if (valve != null) valve.latch(0);
            var hatch = port(breech());
            if (hatch != null) hatch.latch(0);
        }
        phase = formed ? Phase.IDLE : Phase.INVALID;
        sync();
    }

    /** Called by the linked Drop Breech on a rising redstone edge in Manual mode or when unformed. */
    void onBreechPulse(ServerLevel server) {
        if (bounds == null || !operational()) return;
        // The fluid exchange commits before HOLDING_VALVES. Keep the hatch interlocked
        // through the entire hold even after completed has caught up to cycle.
        if (phase == Phase.DROPPING || phase == Phase.DETONATING || phase == Phase.HOLDING_VALVES) return;
        if (formed && !manual()) return;
        var breech = port(breech());
        if (breech == null || !hasCharge()) return;
        if (formed && manual() && phase == Phase.VALVES_CLOSING && remaining == 0 && pendingCharge
                && (!requiresDrive || sealConfirmed()) && cold >= reserved && hot + reserved <= SALT_CAPACITY
                && pressure + gasBatch() <= GAS_CAPACITY) {
            if (!validate(server) || !pendingCharge) return;
            advance(server);
            return;
        }
        // Early Manual Pulse 2 or an unformed chamber with a console: drop live and destroy blocks.
        ItemStack one = charges.copyWithCount(1);
        charges.shrink(1);
        cancelPending();
        breech.triggerDrop(server, one);
    }

    // The control wire is under the external scrubber, away from the top gas pipe,
    // the front Link and the separate, operator-only input above the roof hatch.
    private boolean commandEdge() {
        if (!manual() || !isFormed()) {
            sampleCommand = true;
            return false;
        }
        BlockPos input = worldPosition.relative(front()).below();
        if (!level.isLoaded(input)) {
            sampleCommand = true;
            return false;
        }
        boolean current = level.getSignal(input, Direction.DOWN) > 0;
        boolean edge = !sampleCommand && current && !lastCommand;
        lastCommand = current;
        sampleCommand = false;
        return edge;
    }

    private boolean signal() {
        BlockPos input = breech().above();
        return level.isLoaded(input) && level.getBlockState(input).getSignal(level, input, Direction.UP) > 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel server)) {
            if (!paused && remaining > 0) remaining--;
            if (!paused && interval > 0) interval--;
            if (armed > 0) armed--;
            return;
        }

        if (lastCloseRequest == null || phase == Phase.IDLE && server.getGameTime() % 5 == 0) updateOutputs(server);
        if (dirtyDisplay && server.getGameTime() % 5 == 0) sync();
        if (legacyShell != null) {
            legacyShell.assemble(server, false);
            legacyShell = null;
            setChanged();
        }
        if (bounds != null && (!bounds.loaded(level) || dome != null && !dome.loaded(level))) {
            suspend();
            return;
        }
        if (--scanIn <= 0 || isPulsing() && remaining == 1) {
            if (!validate(server)) return;
        }
        if (paused) return;
        boolean command = commandEdge();
        if (isPulsing()) {
            if (interval > 0) {
                interval--;
                server.blockEntityChanged(worldPosition);
            }
            if (phase == Phase.VALVES_CLOSING && requiresDrive) observeReverseTravel();
            if (phase == Phase.SPRAYING || phase == Phase.DROPPING)
                PacerChamber.spray(server, nozzles, breech(), bounds, remaining, dropProgress(0), dry);
            if (remaining > 0) {
                remaining--;
                server.blockEntityChanged(worldPosition);
            }
            if (remaining == 0) {
                if (phase == Phase.VALVES_CLOSING && pendingCharge) {
                    if (requiresDrive && !sealConfirmed()) return;
                    if (manual()) return; // Pulse 2 arrives on the Drop Breech redstone input.
                    if (!validate(server) || !pendingCharge) return;
                }
                if (phase == Phase.VENTING && requiresDrive && !drive().open()) return;
                advance(server);
            }
            return;
        }
        if (interval > 0) {
            if (--interval == 0) transition(formed ? Phase.IDLE : Phase.INVALID, 0);
            else server.blockEntityChanged(worldPosition);
            return;
        }
        if (armed()) {
            boolean next = operational() && signal();
            boolean trigger = next && !powered;
            powered = next;
            if (--armed == 0) sync();
            if (trigger) {
                armed = 0;
                if (validate(server) && operational() && hasCharge()) start(true);
                else sync();
                return;
            }
        }
        if ((automatic() || command) && ready() && validate(server) && ready()) start(false);
    }

    private void suspend() {
        if (paused) return;
        paused = true;
        sampleCommand = true;
        reverseTravel = 0;
        armed = 0;
        sync();
    }

    private PacerPortBlockEntity port(BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof PacerPortBlockEntity be ? be : null;
    }

    void invalidateStructure() { scanIn = 0; }

    private void unlock(ServerLevel level) {
        bounds.assemble(level, false);
        CavityValidator.assembleShaft(level, wellhead(), bounds, false);
    }

    private boolean validate(ServerLevel server) {
        var head = wellhead();
        var shaft = server.isLoaded(head) && server.getBlockState(head).is(PacerBlocks.WELLHEAD_FLANGE.get())
                ? CavityValidator.scanBorehole(server, head)
                : new CavityValidator.Borehole(null, 0, "legacy_requires_borehole", head);
        Scan scan = CavityValidator.scan(server, worldPosition, front(), bounds == null ? lastShell : bounds, shaft);
        // Preserve the last confirmed leak across reloads while that cell is still open.
        Set<BlockPos> boundary = dome != null ? dome.wall() : "dome_leak".equals(issue) ? Set.of(problem) : Set.of();
        ContainmentDome next = scan.valid() ? ContainmentDome.scan(server, head, boundary) : null;
        if (next != null && !next.valid())
            scan = new Scan(null, Backing.NONE, List.of(), next.issue(), next.position(), false);
        scanIn = 20;
        if (scan.unloaded()) {
            suspend();
            return false;
        }
        int nextAir = next == null ? 0 : next.airVolume();
        int nextLimit = ModConfig.pacerDomeMaxVolume();
        int nextSX = next == null ? 0 : next.spanX();
        int nextSY = next == null ? 0 : next.spanY();
        int nextSZ = next == null ? 0 : next.spanZ();
        boolean refresh = paused || !issue.equals(scan.issue()) || !problem.equals(scan.position())
                || backing != scan.backing() || !nozzles.equals(scan.nozzles()) || formed != scan.valid()
                || !java.util.Objects.equals(bounds, scan.bounds()) || scan.valid() && efficiency != shaft.efficiency()
                || domeAir != nextAir || domeLimit != nextLimit
                || domeSpanX != nextSX || domeSpanY != nextSY || domeSpanZ != nextSZ;
        paused = false;
        boolean same = bounds != null && bounds.equals(scan.bounds());
        if (isPulsing() && (!same || !scan.nozzles().equals(nozzles))) {
            if (pendingCharge) cancelPending();
            else {
                fail(server, scan.issue().equals("valve") ? "valve" : "breach");
                return false;
            }
        }
        if (!same && bounds != null) {
            unlock(server);
            lastShell = bounds;
        }
        if (!scan.valid() && dome != null) {
            if (scan.issue().equals("dome_leak") || scan.issue().equals("dome_too_large"))
                relieve(server, dome, false);
            for (var p : dome.reliefs())
                if (server.isLoaded(p) && server.getBlockEntity(p) instanceof PressureReliefValveBlockEntity relief)
                    relief.updateStatus(domePressure, false);
        }
        formed = scan.valid();
        bounds = scan.bounds();
        issue = scan.issue();
        problem = scan.position();
        nozzles = scan.nozzles();
        backing = scan.backing();
        domeAir = nextAir;
        domeLimit = nextLimit;
        domeSpanX = nextSX;
        domeSpanY = nextSY;
        domeSpanZ = nextSZ;
        if (formed) {
            efficiency = shaft.efficiency();
            legacyRecovery = false;
            lastShell = null;
            dome = next;
            var pending = PacerPanelCleanup.existing(server);
            if (pending != null) {
                pending.claim(bounds);
                pending.claimShaft(head, bounds.throat());
            }
            if (!same || scan.needsAssembly()) bounds.assemble(server, true);
            CavityValidator.assembleShaft(server, head, bounds, true);
            ((WellheadFlangeBlockEntity) server.getBlockEntity(head)).link(worldPosition);
            port(breech()).link(worldPosition);
            port(bounds.sump()).link(worldPosition);
            for (BlockPos p : nozzles) port(p).link(worldPosition);
            port(valve()).link(worldPosition);
            if (!isPulsing()) {
                port(valve()).latch(0);
                port(breech()).latch(0);
            }
            for (var p : dome.exchangers())
                if (server.getBlockEntity(p) instanceof HeatExchangerBlockEntity hx) hx.link(worldPosition);
            relieve(server, dome, true);
        } else {
            armed = 0;
            if (server.isLoaded(problem) && !issue.equals("legacy_requires_borehole")
                    && !issue.equals("dome_too_large")) {
                // A narrow red column stays centered on the block named in the Goggles.
                server.sendParticles(DustParticleOptions.REDSTONE, problem.getX() + .5, problem.getY() + .65,
                        problem.getZ() + .5, 10, .12, .32, .12, .01);
            }
        }
        if (!isPulsing()) phase = !formed ? Phase.INVALID : interval > 0 ? Phase.COOLDOWN : Phase.IDLE;
        if (refresh) sync();
        return true;
    }

    private void relieve(ServerLevel server, ContainmentDome enclosure, boolean sealed) {
        boolean vented = false;
        for (var p : enclosure.reliefs()) {
            if (!server.isLoaded(p) || !(server.getBlockEntity(p) instanceof PressureReliefValveBlockEntity relief))
                continue;
            if (!vented && (pressure >= GAS_CAPACITY * 9 / 10 || !sealed && domePressure > 0)) {
                vented = true;
                int bleed = Math.max(0, pressure - GAS_CAPACITY * 3 / 4);
                pressure -= bleed;
                domePressure += bleed;
                boolean burst = !sealed || domePressure > GAS_CAPACITY;
                if (burst) domePressure = 0;
                relief.triggerVent(server, bleed, domePressure, sealed);
                if (burst) PacerChamber.reliefBurst(server, p, enclosure.wall());
                changed();
            }
            relief.updateStatus(domePressure, sealed);
        }
    }

    private void start(boolean forced) {
        reserved = batchSize();
        high = charges.is(ModItems.HIGH_YIELD_FUSION_CAPSULE.get());
        dry = forced && cold < reserved;
        overpressure = forced && (gasBatch() + pressure > GAS_CAPACITY || hot + reserved > SALT_CAPACITY);
        pendingCharge = !forced;
        requiresDrive = !forced && (manual() || drive().present());
        reverseTravel = 0;
        if (forced) charges.shrink(1);
        cycle++;
        interval = ModConfig.pacerPulseCooldownTicks();
        scanIn = 20;
        transition(Phase.SPRAYING, 20);
    }

    // ENABLED changes at the travel endpoints. A valve reopened only partway also
    // reports disabled. Require a full reverse stroke before accepting a new release.
    private void observeReverseTravel() {
        var valve = drive();
        float previous = reverseTravel;
        reverseTravel = valve.speed() < 0 ? Math.min(320, previous - valve.speed()) : 0;
        if ((previous >= 320) != (reverseTravel >= 320)) sync();
    }

    private boolean sealConfirmed() {
        return reverseTravel >= 320 && drive().closed();
    }

    private void transition(Phase next, int duration) {
        phase = next;
        remaining = duration;
        sync();
    }

    private boolean latched() {
        var valve = port(valve());
        var hatch = port(breech());
        return valve != null && valve.sealed(worldPosition, cycle)
                && hatch != null && hatch.sealed(worldPosition, cycle);
    }

    private void advance(ServerLevel server) {
        switch (phase) {
            case SPRAYING -> transition(Phase.VALVES_CLOSING, 10);
            case VALVES_CLOSING -> {
                if (!formed) {
                    fail(server, "valve");
                    return;
                }
                if (pendingCharge) {
                    if (!hasCharge() || cold < reserved || hot + reserved > SALT_CAPACITY
                            || pressure + gasBatch() > GAS_CAPACITY) {
                        cancelPending();
                        return;
                    }
                    charges.shrink(1);
                    pendingCharge = false;
                }
                port(valve()).latch(cycle);
                port(breech()).latch(cycle);
                PacerChamber.clang(server, valve());
                if (latched()) transition(Phase.DROPPING, dropTicks());
                else fail(server, "valve");
            }
            case DROPPING -> transition(Phase.DETONATING, 1);
            case DETONATING -> {
                if (!latched()) fail(server, "valve");
                else if (dry || cold < reserved) fail(server, "dry");
                else if (overpressure || pressure + gasBatch() > GAS_CAPACITY || hot + reserved > SALT_CAPACITY)
                    fail(server, "breach");
                else {
                    if (completed != cycle) {
                        cold -= reserved;
                        hot += reserved;
                        heatBudget = Math.min(2 * SALT_CAPACITY, heatBudget
                                + (reserved / HeatExchangerBlockEntity.SALT_BATCH)
                                * (int) Math.round(HeatExchangerBlockEntity.WATER_BATCH * (efficiency - 1)));
                        pressure += gasBatch();
                        completed = cycle;
                        PacerChamber.pulse(server, bounds.center());
                        PacerMilestones.award(server, worldPosition, "pacer_pulse");
                    }
                    transition(Phase.HOLDING_VALVES, ModConfig.pacerBlastValveCloseTicks());
                }
            }
            case HOLDING_VALVES -> {
                if (!latched()) {
                    fail(server, "valve");
                    return;
                }
                port(valve()).latch(0);
                port(breech()).latch(0);
                transition(Phase.VENTING, 20);
            }
            case VENTING -> {
                reserved = 0;
                requiresDrive = high = false;
                transition(interval > 0 ? Phase.COOLDOWN : Phase.IDLE, 0);
            }
            default -> { }
        }
    }

    private void fail(ServerLevel server, String cause) {
        Bounds lost = bounds;
        completed = cycle;
        reserved = interval = remaining = armed = 0;
        dry = overpressure = high = pendingCharge = requiresDrive = false;
        mode = Mode.STANDBY;
        phase = Phase.INVALID;
        // A disabled or canceled explosion may have left every panel untouched. Inspect
        // the actual shell before unlocking anything, including cosmetic block states.
        PacerChamber.rupture(server, lost, cause);
        if (!isRemoved() && validate(server)) {
            issue = cause;
            problem = lost.center();
            sync();
        }
    }

    void dismantle() {
        if (level instanceof ServerLevel server) {
            if (dome != null) {
                for (BlockPos p : dome.reliefs())
                    if (server.isLoaded(p) && server.getBlockEntity(p) instanceof PressureReliefValveBlockEntity relief)
                        relief.updateStatus(0, false);
            }
            if (bounds != null) unlock(server);
            if (legacyShell != null) legacyShell.assemble(server, false);
        }
        bounds = null;
        if (!charges.isEmpty()) {
            Block.popResource(level, worldPosition, charges);
            charges = ItemStack.EMPTY;
        }
    }

    private int dropTicks() { return 10 + (int) Math.ceil(3 * Math.sqrt(dropDistance())); }
    int dropDistance() { return bounds == null ? 0 : breech().getY() - bounds.center().getY(); }

    float dropProgress(float partialTick) {
        if (bounds == null) return -1;
        if (paused) partialTick = 0;
        if (phase == Phase.DETONATING) return 1;
        if (phase != Phase.DROPPING) return -1;
        return Math.clamp(1f - (remaining - partialTick) / dropTicks(), 0, 1);
    }

    float shutter(float partialTick) {
        float progress = dropProgress(partialTick);
        return progress < 0 ? 0 : Math.clamp((1 - progress) * 2.5f, 0, 1);
    }

    float valveProgress(float partialTick) {
        if (!isFormed()) return 0;
        return switch (phase) {
            case IDLE, COOLDOWN, SPRAYING -> 1;
            case VALVES_CLOSING -> Math.clamp((remaining - partialTick) / 10f, 0, 1);
            case VENTING -> Math.clamp((20 - remaining + partialTick) / 10f, 0, 1);
            default -> 0;
        };
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider reg, boolean clientPacket) {
        super.write(tag, reg, clientPacket);
        tag.putInt("PacerVersion", 2);
        tag.putBoolean("LegacyRecovery", legacyRecovery);
        tag.putInt("HeatBudget", heatBudget);
        tag.putInt("DomePressure", domePressure);
        tag.putInt("DomeAir", domeAir);
        if (domeLimit > 0) tag.putInt("DomeLimit", domeLimit);
        tag.putInt("DomeSpanX", domeSpanX);
        tag.putInt("DomeSpanY", domeSpanY);
        tag.putInt("DomeSpanZ", domeSpanZ);
        tag.putDouble("Efficiency", efficiency);
        tag.putString("Phase", phase.name());
        tag.putInt("Remaining", remaining);
        tag.putInt("Interval", interval);
        tag.putLong("Cycle", cycle);
        tag.putLong("Completed", completed);
        tag.putInt("Reserved", reserved);
        tag.putBoolean("High", high);
        tag.putBoolean("Dry", dry);
        tag.putBoolean("Overpressure", overpressure);
        tag.putBoolean("Auto", automatic());
        tag.putBoolean("Manual", manual());
        tag.putBoolean("PendingCharge", pendingCharge);
        tag.putBoolean("RequiresDrive", requiresDrive);
        if (clientPacket) tag.putFloat("Reverse", reverseTravel);
        tag.putBoolean("Formed", formed);
        tag.putBoolean("Paused", paused);
        tag.putString("Issue", issue);
        tag.putLong("Problem", problem.asLong());
        tag.putString("Backing", backing.name());
        if (bounds != null) {
            tag.putLong("Min", bounds.min().asLong());
            tag.putLong("Max", bounds.max().asLong());
            tag.putLongArray("Nozzles", nozzles.stream().mapToLong(BlockPos::asLong).toArray());
        }
        if (lastShell != null && !clientPacket) {
            tag.putLong("PreviousMin", lastShell.min().asLong());
            tag.putLong("PreviousMax", lastShell.max().asLong());
        }
        tag.put("Charges", charges.saveOptional(reg));
        tag.putInt("Cold", cold);
        tag.putInt("Hot", hot);
        tag.putInt("Pressure", pressure);
        // Arming is intentionally session-local and never survives reloading the console.
        if (clientPacket) tag.putInt("Armed", armed);
    }

    private boolean validLocation(Bounds shell) {
        if (shell == null || !shell.supported()) return false;
        int distance = worldPosition.getY() - shell.max().getY();
        return distance >= 4 && distance <= 128 && wellhead().below(distance).equals(shell.throat());
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider reg, boolean clientPacket) {
        super.read(tag, reg, clientPacket);
        phase = Arrays.stream(Phase.values()).filter(v -> v.name().equals(tag.getString("Phase")))
                .findFirst().orElse(Phase.INVALID);
        backing = Arrays.stream(Backing.values()).filter(v -> v.name().equals(tag.getString("Backing")))
                .findFirst().orElse(Backing.NONE);
        remaining = Math.clamp(tag.getInt("Remaining"), 0, 1200);
        interval = Math.clamp(tag.getInt("Interval"), 0, 1200);
        cycle = Math.max(0, tag.getLong("Cycle"));
        completed = Math.clamp(tag.getLong("Completed"), 0, cycle);
        reserved = Math.clamp(tag.getInt("Reserved"), 0, 6_000_000);
        high = tag.getBoolean("High");
        dry = tag.getBoolean("Dry");
        overpressure = tag.getBoolean("Overpressure");
        mode = tag.getBoolean("Manual") ? Mode.MANUAL_CREATE
                : tag.getBoolean("Auto") ? Mode.ASSISTED : Mode.STANDBY;
        pendingCharge = tag.getBoolean("PendingCharge") && (phase == Phase.SPRAYING || phase == Phase.VALVES_CLOSING);
        requiresDrive = tag.getBoolean("RequiresDrive") && isPulsing();
        reverseTravel = clientPacket ? tag.getFloat("Reverse") : 0;
        sampleCommand = true;
        lastCloseRequest = null;
        lastComparator = -1;
        formed = tag.getBoolean("Formed");
        paused = tag.getBoolean("Paused");
        issue = tag.getString("Issue");
        problem = BlockPos.of(tag.getLong("Problem"));
        bounds = tag.contains("Min") && tag.contains("Max")
                ? new Bounds(BlockPos.of(tag.getLong("Min")), BlockPos.of(tag.getLong("Max"))) : null;
        boolean legacy = tag.getInt("PacerVersion") < 2;
        legacyRecovery = legacy || tag.getBoolean("LegacyRecovery");
        legacyShell = legacy && bounds != null && bounds.supported() && bounds.contains(worldPosition) ? bounds : null;
        if (!validLocation(bounds)) bounds = null;
        if (legacy) {
            bounds = null;
            mode = Mode.STANDBY;
            issue = "legacy_requires_borehole";
            problem = wellhead();
            paused = false;
            remaining = interval = 0;
        }
        dome = null;
        heatBudget = Math.clamp(tag.getInt("HeatBudget"), 0, 2 * SALT_CAPACITY);
        domePressure = Math.clamp(tag.getInt("DomePressure"), 0, GAS_CAPACITY);
        domeAir = Math.max(0, tag.getInt("DomeAir"));
        domeLimit = Math.max(0, tag.getInt("DomeLimit"));
        domeSpanX = Math.max(0, tag.getInt("DomeSpanX"));
        domeSpanY = Math.max(0, tag.getInt("DomeSpanY"));
        domeSpanZ = Math.max(0, tag.getInt("DomeSpanZ"));
        efficiency = Math.clamp(tag.getDouble("Efficiency"), 1, 2);
        lastShell = tag.contains("PreviousMin") && tag.contains("PreviousMax")
                ? new Bounds(BlockPos.of(tag.getLong("PreviousMin")), BlockPos.of(tag.getLong("PreviousMax"))) : null;
        if (!validLocation(lastShell)) lastShell = null;
        nozzles = Arrays.stream(tag.getLongArray("Nozzles")).limit(104).mapToObj(BlockPos::of).toList();
        charges = ItemStack.parseOptional(reg, tag.getCompound("Charges"));
        cold = Math.clamp(tag.getInt("Cold"), 0, SALT_CAPACITY);
        hot = Math.clamp(tag.getInt("Hot"), 0, SALT_CAPACITY);
        pressure = Math.clamp(tag.getInt("Pressure"), 0, GAS_CAPACITY);
        armed = clientPacket ? tag.getInt("Armed") : 0;
        powered = false;
        scanIn = 0;
        if (bounds == null || isPulsing() && (reserved == 0 || cycle == 0)) {
            phase = Phase.INVALID;
            pendingCharge = requiresDrive = false;
            formed = false;
            reserved = 0;
        }
    }
}
