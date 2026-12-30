package com.zet.modernindustry.power.pacer;

import java.util.ArrayList;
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
import com.zet.modernindustry.ModernIndustry;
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
    public static final int GAS_CAPACITY = 16_000;
    public static int gasCapacity() { return ModConfig.pacerGasCapacityMb(); }
    private static final String PREFIX = "modernindustry.pacer.";

    public enum Mode { STANDBY, ASSISTED, MANUAL_CREATE }

    public enum Phase {
        INVALID, IDLE, SPRAYING, VALVES_CLOSING, DROPPING, DETONATING, HOLDING_VALVES, VENTING, COOLDOWN
    }

    public enum ChargeTier {
        STANDARD, HIGH_YIELD, CATALYTIC;

        public static ChargeTier of(ItemStack stack) {
            if (stack.is(ModItems.CATALYTIC_FUSION_CAPSULE.get())) return CATALYTIC;
            if (stack.is(ModItems.HIGH_YIELD_FUSION_CAPSULE.get())) return HIGH_YIELD;
            return STANDARD;
        }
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
    // Extra water/steam-eq that may be boiled by depth-bonus heat from paid pulses. Shared by parallel banks.
    private int heatBudget;
    // PACER 2.1 subterranean cavity thermal reservoir (stored atomically in the console BE only).
    private long heatStore;
    private long maxHeatStore;
    private int heatTier;
    private int heatRemainder;
    private double decayRemainder;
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
        int baseEq = ModConfig.pacerExchangerBaseSteamPerHundred();
        int amount = Math.min(heatBudget, (int) Math.round(baseEq * (efficiency - 1)));
        if (execute && amount > 0) {
            heatBudget -= amount;
            setChanged();
        }
        return amount;
    }

    public long heatStore() { return heatStore; }
    public long maxHeatStore() {
        if (maxHeatStore > 0) return maxHeatStore;
        return bounds == null ? 0 : bounds.maxHeatStore(backing);
    }
    public int heatTier() { return heatTier; }
    public int heatPercent() {
        long max = maxHeatStore();
        return max <= 0 ? 0 : Math.clamp((int) Math.round(100.0 * heatStore / max), 0, 100);
    }
    public int coreTempK() {
        long max = maxHeatStore();
        return max <= 0 ? 300 : 300 + (int) Math.round(1300.0 * Math.clamp((double) heatStore / max, 0.0, 1.0));
    }
    public int estRuntimeSeconds() {
        if (heatStore <= 0) return 0;
        double steamEq = heatStore * (ModConfig.pacerExchangerBaseSteamPerHundred() / 100.0) * efficiency;
        double burnPerSec = ModConfig.megaTurbineSteamDrainPerTick() * 20.0;
        return burnPerSec <= 0 ? 0 : (int) Math.round(steamEq / burnPerSec);
    }
    public long pulseHeat() {
        return bounds == null ? 0 : bounds.pulseHeat(backing,
                reserved == 0 ? ChargeTier.of(charges) : chargeTier);
    }
    public int loopMinSalt() {
        return bounds == null ? 0 : bounds.loopMinSalt(backing);
    }

    private static int targetHeatTier(long store, long max, int current) {
        if (store <= 0 || max <= 0) return 0;
        double p = (double) store / max;
        double[] up = { 0.0, 0.05, 0.25, 0.50, 0.80 };
        double[] dn = { 0.0, 0.03, 0.23, 0.48, 0.78 };
        int t = current;
        while (t < 4 && p >= up[t + 1]) t++;
        while (t > 0 && p < dn[t]) t--;
        return t;
    }

    private void addDepthBonus(long saltMoved) {
        if (saltMoved <= 0) return;
        long bonusPerHundred = Math.round(ModConfig.pacerExchangerBaseSteamPerHundred() * (efficiency - 1));
        if (bonusPerHundred <= 0) return;
        long scaled = saltMoved * bonusPerHundred + heatRemainder;
        long add = scaled / 100L;
        heatRemainder = (int) (scaled % 100L);
        heatBudget = (int) Math.min(4_000_000L, heatBudget + add);
    }

    private void reheatSalt(long maxMove) {
        if (heatStore <= 0 || cold <= 0 || hot >= SALT_CAPACITY || maxMove <= 0) return;
        long move = Math.min(Math.min(cold, SALT_CAPACITY - hot), Math.min(heatStore, maxMove));
        if (move <= 0) return;
        cold -= (int) move;
        hot += (int) move;
        heatStore -= move;
        addDepthBonus(move);
        changed();
    }

    private void tickThermalReservoir(ServerLevel server) {
        if (heatStore > 0) {
            double lossPerDay = ModConfig.pacerCavityAmbientLossPerDay() * backing.ambientLossFactor();
            if (lossPerDay > 0.0) {
                decayRemainder += heatStore * (lossPerDay / 24000.0);
                if (decayRemainder >= 1.0) {
                    long loss = Math.min(heatStore, (long) decayRemainder);
                    decayRemainder -= loss;
                    heatStore -= loss;
                    changed();
                }
            }
        } else if (decayRemainder != 0.0) {
            decayRemainder = 0.0;
        }
        long maxPerTick = Math.max(40L, ModConfig.pacerExchangerMaxSaltPerSec() * 4L / 20L);
        reheatSalt(maxPerTick);
        int nextTier = targetHeatTier(heatStore, maxHeatStore(), heatTier);
        if (nextTier != heatTier && bounds != null) {
            heatTier = nextTier;
            bounds.applyHeatLevel(server, heatTier);
            CavityValidator.applyShaftHeatLevel(server, wellhead(), bounds, heatTier);
            changed();
        }
    }
    private int cold, hot, pressure, helium3Store;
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
    private ChargeTier chargeTier = ChargeTier.STANDARD;
    private int armed;
    private boolean powered;
    private int scanIn;
    private boolean dirtyDisplay;
    private String lastDiagWait = "";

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
    public int helium3() { return helium3Store; }
    public int chargeCount() { return charges.getCount(); }
    public int ticksRemaining() { return Math.max(interval, remaining); }
    public boolean highYield() { return high; }
    public ChargeTier chargeTier() { return chargeTier; }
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
        ChargeTier tier = reserved == 0 ? ChargeTier.of(charges) : chargeTier;
        return tier == ChargeTier.HIGH_YIELD ? 500 : 250;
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
        int limit = pendingCharge ? Math.max(0, cold + hot - loopMinSalt()) : hot;
        int drained = Math.clamp(amount, 0, Math.min(hot, limit));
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

    /** Dedicated discovery-drop channel for the Gas Scrubber's DOWN-only Helium-3 port. */
    public int recoverHelium3(BlockPos scrubber, int requested) {
        if (isRemoved() || helium3Store <= 0 || requested <= 0 || !(level instanceof ServerLevel) || !operational()
                || !worldPosition.relative(front()).equals(scrubber) || !level.isLoaded(scrubber)
                || !(level.getBlockEntity(scrubber) instanceof GasScrubberBlockEntity be)
                || be.getBlockState().getValue(GasScrubberBlock.FACING) != front().getOpposite()
                || be.getSpeed() == 0) return 0;
        int extracted = Math.min(requested, helium3Store);
        helium3Store -= extracted;
        changed();
        return extracted;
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
        int minSalt = loopMinSalt();
        var outlet = drive();
        if ((manual() || outlet.present()) && !outlet.open()) return false;
        return cold + hot >= minSalt
                && heatStore + pulseHeat() <= maxHeatStore()
                && gasBatch() <= gasCapacity() - pressure;
    }

    public int comparator() {
        if (!isFormed()) return 0;
        if (ready()) return 15;
        long max = maxHeatStore();
        if (heatStore > 0 && max > 0) return Math.clamp(1 + (int) Math.ceil(13.0 * heatStore / max), 1, 15);
        if (hot > 0) return Math.clamp(1 + (int) Math.ceil(13.0 * hot / SALT_CAPACITY), 1, 15);
        return isPulsing() ? 1 : 0;
    }

    public List<Component> blockingReasons() {
        List<Component> reasons = new ArrayList<>();
        if (paused) {
            reasons.add(text("unloaded"));
            return reasons;
        }
        if (!issue.isEmpty()) {
            if ("dome_too_large".equals(issue)) {
                int max = domeLimit > 0 ? domeLimit : ModConfig.pacerDomeMaxVolume();
                int side = (int) Math.cbrt(max);
                reasons.add(text(issue, max, domeSpanX, domeSpanY, domeSpanZ, side));
            } else {
                reasons.add(text(issue, problem.toShortString()));
            }
            return reasons;
        }
        if (!isFormed()) {
            reasons.add(text("invalid"));
            return reasons;
        }
        if (phase != Phase.IDLE) return reasons;
        if (!hasCharge()) {
            reasons.add(text("charge"));
            return reasons;
        }
        int minSalt = loopMinSalt();
        if (cold + hot < minSalt) reasons.add(text("cold", minSalt - (cold + hot)));
        int gasNeed = gasBatch() + pressure - gasCapacity();
        if (gasNeed > 0) reasons.add(text("pressure", gasNeed));
        if (heatStore + pulseHeat() > maxHeatStore()) reasons.add(text("heat_full", heatPercent()));
        var outlet = drive();
        if ((manual() || outlet.present()) && !outlet.open()) reasons.add(text("reopen"));
        return reasons;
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
        if (!isFormed()) return text("invalid");
        if (requiresDrive && phase == Phase.VENTING && !drive().open()) return text("reopen");
        if (phase == Phase.VALVES_CLOSING && remaining == 0) {
            if (requiresDrive && !sealConfirmed()) return text("reverse");
            if (manual()) return text("release");
        }
        if (phase != Phase.IDLE) return text(phase.name().toLowerCase(Locale.ROOT), remaining);
        List<Component> reasons = blockingReasons();
        if (!reasons.isEmpty()) return reasons.getFirst();
        return text(manual() ? "spray_request" : automatic() ? "ready" : "standby");
    }

    public MutableComponent riserLabel() {
        if (!isFormed()) return text("riser_unknown");
        return text("riser", depth(), String.format(Locale.ROOT, "%.3f", efficiency));
    }

    public MutableComponent domeLabel() {
        int cap = gasCapacity();
        if (isFormed()) {
            int max = domeLimit > 0 ? domeLimit : ModConfig.pacerDomeMaxVolume();
            return text("dome_sealed", domePressure, cap, domeAir, max);
        }
        String key = !paused && "dome_leak".equals(issue) ? "dome_open" : "dome_unknown";
        return text(key, domePressure, cap);
    }

    public MutableComponent thermalLabel() {
        return text("thermal", coreTempK(), heatPercent(), estRuntimeSeconds() / 60, estRuntimeSeconds() % 60);
    }

    @javax.annotation.Nullable
    public MutableComponent projectedTierLabel() {
        if (bounds == null || isPulsing() || charges.isEmpty()) return null;
        long projected = heatStore + pulseHeat();
        return projected > maxHeatStore() ? text("heat_full", heatPercent())
                : text("projected_tier", targetHeatTier(projected, maxHeatStore(), heatTier));
    }

    private static MutableComponent text(String key, Object... args) {
        return Component.translatable(PREFIX + key, args);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        tooltip.add(modeLabel());
        List<Component> blockers = blockingReasons();
        if (mode != Mode.STANDBY || !ready()) {
            tooltip.add(status());
            // Show secondary interlocks (e.g. simultaneous salt shortage and heat_full).
            if (phase == Phase.IDLE && !armed() && blockers.size() > 1) {
                for (int i = 1; i < blockers.size(); i++) tooltip.add(blockers.get(i));
            }
        }
        if (manual() || requiresDrive || drive().present()) tooltip.add(driveLabel());
        tooltip.add(domeLabel());
        if (bounds != null) {
            tooltip.add(thermalLabel());
            if (!isPulsing() && !charges.isEmpty()) {
                long projected = heatStore + pulseHeat();
                boolean heatBlocked = blockers.stream().anyMatch(c -> c.getString().contains(text("heat_full", heatPercent()).getString()));
                if (projected > maxHeatStore()) {
                    if (!heatBlocked) tooltip.add(text("heat_full", heatPercent()));
                } else {
                    tooltip.add(text("projected_tier", targetHeatTier(projected, maxHeatStore(), heatTier)));
                }
            }
            tooltip.add(riserLabel());
            tooltip.add(text("size", bounds.width(), bounds.height(), bounds.depth(),
                    text(backing.name().toLowerCase(Locale.ROOT))));
            tooltip.add(text("salt", cold, hot, SALT_CAPACITY));
            tooltip.add(text("buffer", pressure, gasCapacity(), chargeCount()));
            tooltip.add(text("batch", batchSize(), gasBatch(), ticksRemaining()));
        }
        if (recovering() && (!charges.isEmpty() || cold + hot + pressure > 0)) {
            tooltip.add(text("recovery", chargeCount(), cold, hot, pressure));
        } else tooltip.add(text("controls"));
        return true;
    }

    @Override public int getMinValue() { return 0; }
    @Override public int getMaxValue() { return gasCapacity(); }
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
        chargeTier = ChargeTier.STANDARD;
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
                && (!requiresDrive || sealConfirmed()) && cold + hot >= loopMinSalt()
                && heatStore + pulseHeat() <= maxHeatStore()
                && pressure + gasBatch() <= gasCapacity()) {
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
        if (formed && bounds != null) tickThermalReservoir(server);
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
        if (automatic() && phase == Phase.IDLE && isFormed() && ModConfig.pacerDiagnosticSnapshots()) {
            String waitSig = diagnosticWaitSignature();
            if (!waitSig.equals(lastDiagWait)) {
                lastDiagWait = waitSig;
                if (!waitSig.isEmpty()) logDiagnostic(server, "wait");
            }
        } else if (!lastDiagWait.isEmpty() && phase != Phase.IDLE) {
            lastDiagWait = "";
        }
        if ((automatic() || command) && ready() && validate(server) && ready()) start(false);
    }

    private void suspend() {
        if (paused) return;
        paused = true;
        sampleCommand = true;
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
            maxHeatStore = bounds.maxHeatStore(backing);
            if (heatStore > maxHeatStore) heatStore = maxHeatStore;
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
            heatTier = targetHeatTier(heatStore, maxHeatStore, heatTier);
            bounds.applyHeatLevel(server, heatTier);
            CavityValidator.applyShaftHeatLevel(server, head, bounds, heatTier);
            ((WellheadFlangeBlockEntity) server.getBlockEntity(head)).link(worldPosition);
            port(breech()).link(worldPosition);
            port(bounds.sump()).link(worldPosition);
            for (BlockPos p : nozzles) port(p).link(worldPosition);
            port(valve()).link(worldPosition);
            if (!isPulsing()) {
                port(valve()).latch(0);
                port(breech()).latch(0);
            }
            for (var p : dome.exchangers()) {
                var be = server.getBlockEntity(p);
                if (be instanceof HeatExchangerBlockEntity hx) hx.link(worldPosition);
                else if (be instanceof FlashExchangerBlockEntity fx) fx.link(worldPosition);
            }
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
        int cap = gasCapacity();
        boolean vented = false;
        for (var p : enclosure.reliefs()) {
            if (!server.isLoaded(p) || !(server.getBlockEntity(p) instanceof PressureReliefValveBlockEntity relief))
                continue;
            if (!vented && (pressure >= cap * 9 / 10 || !sealed && domePressure > 0)) {
                vented = true;
                int bleed = Math.max(0, pressure - cap * 3 / 4);
                pressure -= bleed;
                domePressure += bleed;
                boolean burst = !sealed || domePressure > cap;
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
        chargeTier = ChargeTier.of(charges);
        high = chargeTier != ChargeTier.STANDARD;
        int minSalt = loopMinSalt();
        dry = forced && (cold + hot < minSalt);
        overpressure = forced && (gasBatch() + pressure > gasCapacity() || heatStore + pulseHeat() > maxHeatStore());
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

    private String diagnosticWaitSignature() {
        List<Component> reasons = blockingReasons();
        if (reasons.isEmpty()) return "";
        StringBuilder sig = new StringBuilder();
        for (Component r : reasons) {
            if (!sig.isEmpty()) sig.append("|");
            sig.append(r.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc
                    ? tc.getKey() : r.getString());
        }
        return sig.toString();
    }

    private void logDiagnostic(ServerLevel server, String event) {
        if (!ModConfig.pacerDiagnosticSnapshots()) return;
        var valve = drive();
        StringBuilder banks = new StringBuilder("[");
        if (dome != null) {
            boolean first = true;
            Set<BlockPos> seenBanks = new java.util.HashSet<>();
            for (BlockPos p : dome.exchangers()) {
                if (!server.isLoaded(p)) {
                    if (!first) banks.append(",");
                    banks.append("unloaded@").append(p.toShortString());
                    first = false;
                    continue;
                }
                var be = server.getBlockEntity(p);
                if (be instanceof HeatExchangerBlockEntity hx) {
                    if (!first) banks.append(",");
                    banks.append("hx@").append(p.toShortString())
                            .append("{mode=").append(hx.getOutputMode().name())
                            .append(",hot=").append(hx.getHotAmount())
                            .append(",cold=").append(hx.getColdAmount())
                            .append(",water=").append(hx.getWaterAmount())
                            .append(",out=").append(hx.getSteamAmount())
                            .append(",rate=").append(hx.getSteamRate()).append("}");
                    first = false;
                } else if (be instanceof FlashExchangerBlockEntity fx) {
                    BlockPos root = fx.bankPosition();
                    if (!seenBanks.add(root)) continue;
                    if (!first) banks.append(",");
                    if (!fx.isControllerLoaded()) {
                        banks.append("fx-unloaded@").append(root.toShortString());
                    } else {
                        banks.append("fx@").append(root.toShortString())
                                .append("{size=").append(fx.getPoolSize())
                                .append(",mode=").append(fx.getOutputMode().name())
                                .append(",hot=").append(fx.getHotAmount())
                                .append(",cold=").append(fx.getColdAmount())
                                .append(",water=").append(fx.getWaterAmount())
                                .append(",out=").append(fx.getSteamAmount())
                                .append(",rate=").append(fx.getSteamRate())
                                .append(",paused=").append(fx.isPausedThreshold())
                                .append(",unavail=").append(fx.isUnavailable()).append("}");
                    }
                    first = false;
                }
            }
        }
        banks.append("]");
        ChargeTier tier = reserved == 0 ? ChargeTier.of(charges) : chargeTier;
        List<String> reasons = blockingReasons().stream().map(Component::getString).toList();
        ModernIndustry.LOGGER.info(
                "PACER_DIAG t={} event={} pos={} mode={} phase={} formed={} paused={} cold={} hot={} minSalt={} "
                        + "heat={}/{} tier={} pulseHeat={} charges={} chargeTier={} gas={}/{} domeGas={} he3={} "
                        + "valve={}/open={}/closed={}/rpm={} banks={} wait={}",
                server.getGameTime(), event, worldPosition.toShortString(), mode.name(), phase.name(),
                formed, paused, cold, hot, loopMinSalt(), heatStore, maxHeatStore(), heatTier, pulseHeat(),
                chargeCount(), tier.name(), pressure, gasCapacity(), domePressure, helium3Store,
                valve.present(), valve.open(), valve.closed(), valve.speed(), banks, reasons);
    }

    private void transition(Phase next, int duration) {
        phase = next;
        remaining = duration;
        sync();
        if (level instanceof ServerLevel server) logDiagnostic(server, "phase:" + next.name());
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
                    if (!hasCharge() || cold + hot < loopMinSalt()
                            || heatStore + pulseHeat() > maxHeatStore()
                            || pressure + gasBatch() > gasCapacity()) {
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
                else if (dry || cold + hot < loopMinSalt()) fail(server, "dry");
                else if (overpressure || pressure + gasBatch() > gasCapacity() || heatStore + pulseHeat() > maxHeatStore())
                    fail(server, "breach");
                else {
                    if (completed != cycle) {
                        maxHeatStore = bounds.maxHeatStore(backing);
                        heatStore = Math.min(maxHeatStore, heatStore + bounds.pulseHeat(backing, chargeTier));
                        reheatSalt(SALT_CAPACITY);
                        heatTier = targetHeatTier(heatStore, maxHeatStore, heatTier);
                        bounds.applyHeatLevel(server, heatTier);
                        CavityValidator.applyShaftHeatLevel(server, wellhead(), bounds, heatTier);
                        pressure += gasBatch();
                        // Atomic balanced Phase 3 residue deposit into Residue Sump Drain (completed != cycle).
                        var sumpPort = port(bounds.sump());
                        if (sumpPort != null) {
                            var rng = server.random;
                            sumpPort.depositResidue(ModItems.IRRADIATED_SALT.asStack(2));
                            if (chargeTier == ChargeTier.STANDARD) {
                                if (rng.nextFloat() < 0.5f)
                                    sumpPort.depositResidue(ModItems.IRRADIATED_ASH.asStack(1));
                            } else {
                                sumpPort.depositResidue(ModItems.IRRADIATED_ASH.asStack(1));
                                boolean saltDome = backing == Backing.NATURAL || backing == Backing.ROCK_SALT;
                                if (saltDome && rng.nextFloat() < 0.25f)
                                    sumpPort.depositResidue(ModItems.FUSED_SALT_CRYSTAL.asStack(1));
                            }
                        }
                        if (chargeTier == ChargeTier.HIGH_YIELD) {
                            int heDrop = 25 + server.random.nextInt(26);
                            helium3Store = Math.min(GasScrubberBlockEntity.CAPACITY, helium3Store + heDrop);
                        }
                        completed = cycle;
                        int radius = chargeTier == ChargeTier.CATALYTIC ? 112
                                : chargeTier == ChargeTier.HIGH_YIELD ? 96 : 48;
                        float intensity = chargeTier == ChargeTier.CATALYTIC ? 1.6f
                                : chargeTier == ChargeTier.HIGH_YIELD ? 1.35f : 1.0f;
                        PacerChamber.pulse(server, bounds.center(), radius, intensity);
                        PacerMilestones.award(server, worldPosition, "pacer_pulse");
                        logDiagnostic(server, "pulse:" + cycle);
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
                chargeTier = ChargeTier.STANDARD;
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
        chargeTier = ChargeTier.STANDARD;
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
        tag.putInt("PacerVersion", 3);
        tag.putBoolean("LegacyRecovery", legacyRecovery);
        tag.putInt("HeatBudget", heatBudget);
        tag.putLong("HeatStore", heatStore);
        tag.putLong("MaxHeatStore", maxHeatStore);
        tag.putInt("HeatTier", heatTier);
        tag.putInt("HeatRemainder", heatRemainder);
        if (!clientPacket) tag.putDouble("DecayRemainder", decayRemainder);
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
        tag.putString("ChargeTier", chargeTier.name());
        tag.putInt("Helium3Store", helium3Store);
        tag.putBoolean("Dry", dry);
        tag.putBoolean("Overpressure", overpressure);
        tag.putBoolean("Auto", automatic());
        tag.putBoolean("Manual", manual());
        tag.putBoolean("PendingCharge", pendingCharge);
        tag.putBoolean("RequiresDrive", requiresDrive);
        tag.putFloat("Reverse", reverseTravel);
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
        if (tag.contains("ChargeTier")) {
            try { chargeTier = ChargeTier.valueOf(tag.getString("ChargeTier")); }
            catch (IllegalArgumentException ignored) { chargeTier = high ? ChargeTier.HIGH_YIELD : ChargeTier.STANDARD; }
        } else {
            chargeTier = high ? ChargeTier.HIGH_YIELD : ChargeTier.STANDARD;
        }
        high = chargeTier != ChargeTier.STANDARD;
        helium3Store = Math.clamp(tag.getInt("Helium3Store"), 0, GasScrubberBlockEntity.CAPACITY);
        dry = tag.getBoolean("Dry");
        overpressure = tag.getBoolean("Overpressure");
        mode = tag.getBoolean("Manual") ? Mode.MANUAL_CREATE
                : tag.getBoolean("Auto") ? Mode.ASSISTED : Mode.STANDBY;
        pendingCharge = tag.getBoolean("PendingCharge") && (phase == Phase.SPRAYING || phase == Phase.VALVES_CLOSING);
        requiresDrive = tag.getBoolean("RequiresDrive") && isPulsing();
        float rev = tag.getFloat("Reverse");
        reverseTravel = Double.isFinite(rev) ? Math.clamp(rev, 0f, 320f) : 0f;
        sampleCommand = true;
        lastCloseRequest = null;
        lastComparator = -1;
        formed = tag.getBoolean("Formed");
        paused = tag.getBoolean("Paused");
        issue = tag.getString("Issue");
        problem = BlockPos.of(tag.getLong("Problem"));
        bounds = tag.contains("Min") && tag.contains("Max")
                ? new Bounds(BlockPos.of(tag.getLong("Min")), BlockPos.of(tag.getLong("Max"))) : null;
        int version = tag.getInt("PacerVersion");
        boolean legacy = version < 2;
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
        heatBudget = Math.clamp(tag.getInt("HeatBudget"), 0, 4_000_000);
        if (version >= 3) {
            heatStore = Math.clamp(tag.getLong("HeatStore"), 0L, 100_000_000L);
            maxHeatStore = Math.clamp(tag.getLong("MaxHeatStore"), 0L, 100_000_000L);
            if (maxHeatStore > 0L) heatStore = Math.min(heatStore, maxHeatStore);
            heatTier = Math.clamp(tag.getInt("HeatTier"), 0, 4);
            heatRemainder = Math.clamp(tag.getInt("HeatRemainder"), 0, 99);
            decayRemainder = Double.isFinite(tag.getDouble("DecayRemainder"))
                    ? Math.clamp(tag.getDouble("DecayRemainder"), 0.0, 100_000.0) : 0.0;
        } else {
            // Version 2->3: keep bounds & fluids intact; hot salt stays ready without double-counting into heatStore.
            heatStore = 0L;
            maxHeatStore = bounds == null ? 0L : bounds.maxHeatStore(backing);
            heatTier = 0;
            heatRemainder = 0;
            decayRemainder = 0.0;
        }
        domePressure = Math.clamp(tag.getInt("DomePressure"), 0, 64_000);
        domeAir = Math.max(0, tag.getInt("DomeAir"));
        domeLimit = Math.max(0, tag.getInt("DomeLimit"));
        domeSpanX = Math.max(0, tag.getInt("DomeSpanX"));
        domeSpanY = Math.max(0, tag.getInt("DomeSpanY"));
        domeSpanZ = Math.max(0, tag.getInt("DomeSpanZ"));
        double eff = tag.getDouble("Efficiency");
        efficiency = Double.isFinite(eff) ? Math.clamp(eff, 1.0, 2.0) : 1.0;
        lastShell = tag.contains("PreviousMin") && tag.contains("PreviousMax")
                ? new Bounds(BlockPos.of(tag.getLong("PreviousMin")), BlockPos.of(tag.getLong("PreviousMax"))) : null;
        if (!validLocation(lastShell)) lastShell = null;
        nozzles = Arrays.stream(tag.getLongArray("Nozzles")).limit(104).mapToObj(BlockPos::of).toList();
        charges = ItemStack.parseOptional(reg, tag.getCompound("Charges"));
        cold = Math.clamp(tag.getInt("Cold"), 0, SALT_CAPACITY);
        hot = Math.clamp(tag.getInt("Hot"), 0, SALT_CAPACITY);
        pressure = Math.clamp(tag.getInt("Pressure"), 0, 64_000);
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
