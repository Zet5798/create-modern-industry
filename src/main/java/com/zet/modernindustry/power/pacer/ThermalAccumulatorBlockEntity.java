package com.zet.modernindustry.power.pacer;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchObservable;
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
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Insulated salt/heat battery ({@code 1x1x1}–{@code 3x3x5}, max 45 blocks).
 *
 * <p>Unidirectional face contract (single-fluid pipe safe):</p>
 * <ul>
 *   <li>{@code UP}: fill-only hot salt ({@code superheated_molten_salt} = 1× heat-eq,
 *       {@code critical_molten_salt} = 1.5× heat-eq); deposits carrier salt into cold buffer.</li>
 *   <li>{@code DOWN}: drain-only cold {@code molten_salt} return.</li>
 *   <li>{@code EAST}/{@code WEST}: fill-only cold {@code molten_salt} carrier loop.</li>
 *   <li>{@code NORTH}/{@code SOUTH}: drain-only {@code superheated_molten_salt} reheated from battery.</li>
 * </ul>
 * <p>Exposes Core Heat {@code %} (0–100) via Create's {@link ThresholdSwitchObservable}.</p>
 */
public final class ThermalAccumulatorBlockEntity extends SmartBlockEntity
        implements IHaveGoggleInformation, ThresholdSwitchObservable {
    public static final int MAX_POOL = 45;
    public static final int SALT_PER_BLOCK = 32_000;

    private BlockPos controllerPos;
    private int poolSize = 1;
    private boolean poolDirty = true;

    private long heatStore;
    private double decayRemainder;
    private double hotGainRemainder;
    private int coldSalt;
    private int hotSalt; // already heated in older saves
    private long dischargeTick = Long.MIN_VALUE;
    private int reheated;
    private boolean dirty;
    private int lastComparator = -1;

    private final IFluidHandler chargeHotHandler = new FaceHandler(true, false, true);
    private final IFluidHandler returnColdHandler = new FaceHandler(false, true, false);
    private final IFluidHandler fillColdHandler = new FaceHandler(true, true, false);
    private final IFluidHandler dischargeHotHandler = new FaceHandler(false, false, false);

    public ThermalAccumulatorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        controllerPos = pos;
    }

    @Override public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    /** Immutable position for the client mesh. Never resolve a controller from a render thread. */
    public BlockPos bankPosition() { return controllerPos; }

    public boolean isController() {
        return controllerPos == null || controllerPos.equals(worldPosition);
    }

    @Nullable
    private ThermalAccumulatorBlockEntity resolveController() {
        ThermalAccumulatorBlockEntity cur = this;
        for (int hops = 0; hops < MAX_POOL; hops++) {
            if (cur.isController()) return cur;
            if (level == null || !level.isLoaded(cur.controllerPos)) return null;
            if (!(level.getBlockEntity(cur.controllerPos) instanceof ThermalAccumulatorBlockEntity next) || next.isRemoved())
                return null;
            if (next == cur) return cur;
            cur = next;
        }
        return null;
    }

    public ThermalAccumulatorBlockEntity controller() {
        var resolved = resolveController();
        return resolved != null ? resolved : this;
    }

    public int getPoolSize() { return controller().poolSize; }
    public boolean isControllerLoaded() { return resolveController() != null; }
    public long getHeatStore() { return controller().heatStore; }
    public long getMaxHeatStore() {
        return (long) getPoolSize() * ModConfig.pacerThermalAccumulatorCapacityPerBlock();
    }
    public int getColdSalt() { return controller().coldSalt; }
    public int getHotSalt() { return controller().hotSalt; }
    public int getSaltCapacity() { return getPoolSize() * SALT_PER_BLOCK; }

    public int heatPercent() {
        long max = getMaxHeatStore();
        return max <= 0 ? 0 : Math.clamp((int) Math.round(100.0 * getHeatStore() / max), 0, 100);
    }

    public int coreTempK() {
        long max = getMaxHeatStore();
        return max <= 0 ? 300 : 300 + (int) Math.round(1300.0 * Math.clamp((double) getHeatStore() / max, 0.0, 1.0));
    }

    public int comparator() {
        long max = getMaxHeatStore();
        long cur = getHeatStore();
        return max <= 0 ? 0 : Math.clamp((int) Math.ceil(15.0 * cur / max), 0, 15);
    }

    private void changed() {
        dirty = true;
        setChanged();
    }

    void onPoolChanged() {
        if (level == null || level.isClientSide) return;
        recomputePool(worldPosition, null, null);
    }

    void onRemovedFromPool() {
        if (level == null || level.isClientSide) return;
        // Partition strictly within this bank so breaking a controller never lets an
        // unrelated adjacent bank swallow satellites before donor heat/salt transfers.
        var old = resolveController();
        if (old == null) return;
        Set<BlockPos> visited = new LinkedHashSet<>();
        for (Direction side : Direction.values()) {
            BlockPos n = worldPosition.relative(side);
            if (visited.contains(n) || !level.isLoaded(n)
                    || !(level.getBlockEntity(n) instanceof ThermalAccumulatorBlockEntity be)
                    || be.isRemoved() || !old.worldPosition.equals(be.controllerPos)) continue;
            var part = be.members(worldPosition, old.worldPosition);
            visited.addAll(part);
            be.form(part, old == this ? old : null);
        }
    }

    private Set<BlockPos> members(@Nullable BlockPos excluded, BlockPos targetController) {
        Set<BlockPos> found = new LinkedHashSet<>();
        var queue = new ArrayDeque<BlockPos>();
        queue.add(worldPosition);
        found.add(worldPosition);
        while (!queue.isEmpty() && found.size() < MAX_POOL) {
            BlockPos cur = queue.removeFirst();
            for (Direction side : Direction.values()) {
                BlockPos next = cur.relative(side);
                if (next.equals(excluded) || found.contains(next) || !level.isLoaded(next)) continue;
                if (level.getBlockEntity(next) instanceof ThermalAccumulatorBlockEntity be
                        && !be.isRemoved() && targetController.equals(be.controllerPos)) {
                    queue.add(next);
                    found.add(next);
                    if (found.size() == MAX_POOL) break;
                }
            }
        }
        return found;
    }

    // 3x3x5 span is at most 2 blocks away on X/Z from any cell in the bank.
    private boolean complete(Set<BlockPos> group) {
        if (group.size() >= poolSize) return true;
        for (int x : new int[]{-2, 2})
            for (int z : new int[]{-2, 2})
                if (!level.isLoaded(worldPosition.offset(x, 0, z))) return false;
        return true;
    }

    private void recomputePool(BlockPos seed, @Nullable BlockPos excluded,
            @Nullable ThermalAccumulatorBlockEntity donor) {
        if (level == null) return;
        var seedCtrl = resolveController();
        if (excluded == null && seedCtrl != null && !seedCtrl.complete(members(null, seedCtrl.worldPosition)))
            return;
        Set<BlockPos> found = new LinkedHashSet<>();
        var queue = new ArrayDeque<BlockPos>();
        queue.add(seed);
        found.add(seed);
        int minX = seed.getX(), maxX = seed.getX();
        int minY = seed.getY(), maxY = seed.getY();
        int minZ = seed.getZ(), maxZ = seed.getZ();
        while (!queue.isEmpty() && found.size() < MAX_POOL) {
            BlockPos cur = queue.removeFirst();
            for (Direction side : Direction.values()) {
                BlockPos next = cur.relative(side);
                if (next.equals(excluded) || found.contains(next) || !level.isLoaded(next)) continue;
                if (!level.getBlockState(next).is(PacerBlocks.THERMAL_ACCUMULATOR.get())) continue;
                if (excluded == null && level.getBlockEntity(next) instanceof ThermalAccumulatorBlockEntity nbe) {
                    var nCtrl = nbe.resolveController();
                    if (nCtrl == null) continue;
                    if (nCtrl != seedCtrl && (nCtrl.poolSize >= MAX_POOL
                            || !nCtrl.complete(nbe.members(null, nCtrl.worldPosition))))
                        continue;
                }
                int nxMin = Math.min(minX, next.getX()), nxMax = Math.max(maxX, next.getX());
                int nyMin = Math.min(minY, next.getY()), nyMax = Math.max(maxY, next.getY());
                int nzMin = Math.min(minZ, next.getZ()), nzMax = Math.max(maxZ, next.getZ());
                if (nxMax - nxMin + 1 > 3 || nzMax - nzMin + 1 > 3 || nyMax - nyMin + 1 > 5) continue;
                minX = nxMin; maxX = nxMax;
                minY = nyMin; maxY = nyMax;
                minZ = nzMin; maxZ = nzMax;
                found.add(next);
                queue.add(next);
                if (found.size() >= MAX_POOL) break;
            }
        }
        form(found, donor);
    }

    private void form(Set<BlockPos> found, @Nullable ThermalAccumulatorBlockEntity donor) {
        BlockPos root = found.stream().min((a, b) -> {
            if (a.getY() != b.getY()) return Integer.compare(a.getY(), b.getY());
            if (a.getX() != b.getX()) return Integer.compare(a.getX(), b.getX());
            return Integer.compare(a.getZ(), b.getZ());
        }).orElse(worldPosition);
        if (!(level.getBlockEntity(root) instanceof ThermalAccumulatorBlockEntity rootBe)) return;

        // Migrate/merge buffered heat and salt onto the new root before overwriting controllerPos.
        Set<ThermalAccumulatorBlockEntity> sources = new HashSet<>();
        if (donor != null && donor != rootBe) sources.add(donor);
        for (BlockPos p : found) {
            if (level.getBlockEntity(p) instanceof ThermalAccumulatorBlockEntity be && be != rootBe) {
                if (be.heatStore > 0 || be.coldSalt > 0 || be.hotSalt > 0
                        || be.decayRemainder > 0.0 || be.hotGainRemainder > 0.0)
                    sources.add(be);
            }
        }
        for (ThermalAccumulatorBlockEntity src : sources) {
            rootBe.heatStore += src.heatStore;
            rootBe.coldSalt += src.coldSalt;
            rootBe.hotSalt += src.hotSalt;
            src.heatStore = src.coldSalt = src.hotSalt = 0;
            if (src.dischargeTick == level.getGameTime()) {
                if (rootBe.dischargeTick != src.dischargeTick) rootBe.reheated = 0;
                rootBe.dischargeTick = src.dischargeTick;
                rootBe.reheated += src.reheated;
                src.reheated = 0;
            }
            rootBe.decayRemainder = Math.clamp(rootBe.decayRemainder + src.decayRemainder, 0.0, 100_000.0);
            rootBe.hotGainRemainder = Math.clamp(rootBe.hotGainRemainder + src.hotGainRemainder, 0.0, 100.0);
            src.decayRemainder = 0.0;
            src.hotGainRemainder = 0.0;
        }
        // Shrinking a bank must not delete its stored heat or carrier. Block new
        // fills until the excess has been drawn. Combine fractional critical credit.
        long whole = (long) rootBe.hotGainRemainder;
        rootBe.heatStore += whole;
        rootBe.hotGainRemainder -= whole;

        for (BlockPos p : found) {
            if (!(level.getBlockEntity(p) instanceof ThermalAccumulatorBlockEntity be)) continue;
            be.controllerPos = root;
            be.poolSize = p.equals(root) ? found.size() : 1;
            be.poolDirty = false;
            be.lastComparator = -1;
            level.invalidateCapabilities(p);
            level.updateNeighborsAt(p, be.getBlockState().getBlock());
            be.changed();
            be.sendData();
        }
    }

    @Nullable
    public IFluidHandler getFluidHandler(@Nullable Direction side) {
        if (side == null) return null;
        var c = resolveController();
        if (c == null) return null;
        return switch (side) {
            case UP -> c.chargeHotHandler;
            case DOWN -> c.returnColdHandler;
            case EAST, WEST -> c.fillColdHandler;
            case NORTH, SOUTH -> c.dischargeHotHandler;
        };
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) return;
        if (poolDirty) {
            poolDirty = false;
            recomputePool(worldPosition, null, null);
        }
        if (!isController()) return;

        if (heatStore > 0) {
            double lossPerDay = ModConfig.pacerThermalAccumulatorLossPerDay();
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
        int cmp = comparator();
        if (dirty && lastComparator != cmp) {
            lastComparator = cmp;
            if (poolSize > 1)
                for (BlockPos member : members(null, worldPosition))
                    if (!member.equals(worldPosition))
                        level.updateNeighbourForOutputSignal(member, getBlockState().getBlock());
        }
        if (dirty && level.getGameTime() % 5 == 0) {
            dirty = false;
            sendData();
        }
    }

    // All outlets share one conversion budget. Probing a pipe never consumes heat or salt.
    private int availableHot() {
        int used = level != null && dischargeTick == level.getGameTime() ? reheated : 0;
        int budget = Math.max(0, 200 * poolSize - used);
        return hotSalt + (int) Math.min(heatStore, Math.min(budget, coldSalt));
    }

    private final class FaceHandler implements IFluidHandler {
        private final boolean fillOnly;
        private final boolean cold;
        private final boolean acceptCritical;

        private FaceHandler(boolean fillOnly, boolean cold, boolean acceptCritical) {
            this.fillOnly = fillOnly;
            this.cold = cold;
            this.acceptCritical = acceptCritical;
        }

        @Override public int getTanks() { return 1; }
        @Override public int getTankCapacity(int tank) { return tank == 0 ? getSaltCapacity() : 0; }

        @Override
        public FluidStack getFluidInTank(int tank) {
            if (tank != 0 || isRemoved() || !isController()) return FluidStack.EMPTY;
            if (cold) return new FluidStack((Fluid) ModFluids.MOLTEN_SALT.getSource(), coldSalt);
            return acceptCritical ? FluidStack.EMPTY : new FluidStack((Fluid) ModFluids.SUPERHEATED_MOLTEN_SALT.getSource(), availableHot());
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            if (tank != 0 || !fillOnly || stack.isEmpty()) return false;
            if (cold) return stack.getFluid() == ModFluids.MOLTEN_SALT.getSource();
            return stack.getFluid() == ModFluids.SUPERHEATED_MOLTEN_SALT.getSource()
                    || (acceptCritical && stack.getFluid() == ModFluids.CRITICAL_MOLTEN_SALT.getSource());
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (!fillOnly || isRemoved() || !isController() || resource.isEmpty() || !isFluidValid(0, resource)) return 0;
            int saltSpace = Math.max(0, getSaltCapacity() - coldSalt - hotSalt);
            if (saltSpace <= 0) return 0;
            if (cold) {
                int add = Math.min(resource.getAmount(), saltSpace);
                if (action.execute() && add > 0) {
                    coldSalt += add;
                    changed();
                }
                return add;
            }
            double mult = resource.getFluid() == ModFluids.CRITICAL_MOLTEN_SALT.getSource() ? 1.5 : 1.0;
            long heatSpace = getMaxHeatStore() - heatStore;
            if (heatSpace <= 0) return 0;
            int byHeat = (int) Math.min(resource.getAmount(), Math.floor((heatSpace - hotGainRemainder) / mult));
            int add = Math.min(byHeat, saltSpace);
            if (add <= 0 && resource.getAmount() > 0 && mult > 1.0 && heatSpace >= 2) add = 1;
            add = Math.clamp(add, 0, Math.min(resource.getAmount(), saltSpace));
            if (action.execute() && add > 0) {
                double raw = add * mult + hotGainRemainder;
                long gain = Math.min(heatSpace, (long) raw);
                hotGainRemainder = Math.max(0.0, raw - gain);
                heatStore += gain;
                coldSalt += add;
                changed();
            }
            return add;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (fillOnly || resource.isEmpty()) return FluidStack.EMPTY;
            var expected = cold ? ModFluids.MOLTEN_SALT.getSource() : ModFluids.SUPERHEATED_MOLTEN_SALT.getSource();
            return resource.getFluid() == expected ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (fillOnly || maxDrain <= 0 || isRemoved() || !isController()) return FluidStack.EMPTY;
            if (cold) {
                int take = Math.min(maxDrain, coldSalt);
                if (take <= 0) return FluidStack.EMPTY;
                if (action.execute()) {
                    coldSalt -= take;
                    changed();
                }
                return new FluidStack((Fluid) ModFluids.MOLTEN_SALT.getSource(), take);
            }
            int take = Math.min(maxDrain, availableHot());
            if (take <= 0) return FluidStack.EMPTY;
            if (action.execute()) {
                int stored = Math.min(take, hotSalt);
                int convert = take - stored;
                if (level != null && dischargeTick != level.getGameTime()) {
                    dischargeTick = level.getGameTime();
                    reheated = 0;
                }
                hotSalt -= stored;
                reheated += convert;
                coldSalt -= convert;
                heatStore -= convert;
                changed();
            }
            return new FluidStack((Fluid) ModFluids.SUPERHEATED_MOLTEN_SALT.getSource(), take);
        }
    }

    @Override public int getMinValue() { return 0; }
    @Override public int getMaxValue() { return 100; }
    @Override public int getCurrentValue() { return heatPercent(); }
    @Override public MutableComponent format(int value) { return Component.literal(value + "%"); }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        var c = resolveController();
        if (c == null) {
            tooltip.add(Component.translatable("modernindustry.pacer.unloaded"));
            return true;
        }
        tooltip.add(Component.translatable("modernindustry.pacer.accumulator.header", c.poolSize, c.heatPercent()));
        tooltip.add(Component.translatable("modernindustry.pacer.accumulator.heat",
                c.coreTempK(), c.heatStore, c.getMaxHeatStore()));
        tooltip.add(Component.translatable("modernindustry.pacer.accumulator.salt",
                c.coldSalt, c.hotSalt, c.getSaltCapacity()));
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registry, boolean clientPacket) {
        super.write(tag, registry, clientPacket);
        if (controllerPos != null) tag.putLong("Controller", controllerPos.asLong());
        tag.putInt("PoolSize", poolSize);
        tag.putLong("HeatStore", heatStore);
        tag.putInt("ColdSalt", coldSalt);
        tag.putInt("HotSalt", hotSalt);
        if (!clientPacket) {
            tag.putDouble("DecayRemainder", decayRemainder);
            tag.putDouble("HotGainRemainder", hotGainRemainder);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registry, boolean clientPacket) {
        super.read(tag, registry, clientPacket);
        controllerPos = tag.contains("Controller") ? BlockPos.of(tag.getLong("Controller")) : worldPosition;
        poolSize = Math.clamp(tag.getInt("PoolSize"), 1, MAX_POOL);
        heatStore = Math.clamp(tag.getLong("HeatStore"), 0L, 100_000_000L);
        coldSalt = Math.clamp(tag.getInt("ColdSalt"), 0, MAX_POOL * SALT_PER_BLOCK);
        hotSalt = Math.clamp(tag.getInt("HotSalt"), 0, MAX_POOL * SALT_PER_BLOCK - coldSalt);
        decayRemainder = Double.isFinite(tag.getDouble("DecayRemainder"))
                ? Math.clamp(tag.getDouble("DecayRemainder"), 0.0, 100_000.0) : 0.0;
        hotGainRemainder = Double.isFinite(tag.getDouble("HotGainRemainder"))
                ? Math.clamp(tag.getDouble("HotGainRemainder"), 0.0, 100.0) : 0.0;
        // Schematic/template pastes omit absolute Controller coordinates; re-form pool on first tick.
        poolDirty = !clientPacket && !tag.contains("Controller");
    }
}
