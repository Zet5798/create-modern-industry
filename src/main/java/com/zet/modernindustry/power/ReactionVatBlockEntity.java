package com.zet.modernindustry.power;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.registry.ModBlockEntities;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModRecipeTypes;
import com.zet.modernindustry.registry.ModTags;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * Open-topped multiblock cooling &amp; condensing pool.
 *
 * <p>Connected horizontal {@link ReactionVatBlock}s elect the minimum
 * {@code (x, z)} block as controller. Runs any data-driven
 * {@code modernindustry:vat_cooling} recipe (by default:
 * {@code Volatile Electrolyte -> Synthetic Fuel} and exhaust
 * {@code Steam -> Water}) using Create {@code Encased Fan} air streams
 * (boosted 2x by Snow/Ice and 3x by Packed/Blue Ice).</p>
 */
public class ReactionVatBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {

    public static final int CAPACITY_PER_BLOCK = 4000;
    private static final Comparator<BlockPos> POOL_ORDER = Comparator.<BlockPos>comparingInt(BlockPos::getX)
            .thenComparingInt(BlockPos::getZ);
    private static final int EVAL_INTERVAL_TICKS = 10;
    private static final int HORIZONTAL_FAN_RANGE = 8;
    private static final int VERTICAL_FAN_RANGE = 4;

    public enum CoolingTier {
        NONE("none", 0.0f),
        AIR("air", 1.0f),
        CHILLED("chilled", 2.0f),
        FROST("frost", 3.0f);

        public final String key;
        public final float condenseMultiplier;

        CoolingTier(String key, float condenseMultiplier) {
            this.key = key;
            this.condenseMultiplier = condenseMultiplier;
        }
    }

    public enum Mode { IDLE, CONDENSING, SYNTHETIC, COOLING }

    // Only completed recipe output counts. A spinning fan alone is not throughput.
    private final int[] outputHistory = new int[20];
    private int historyIndex, outputRate;
    private Mode mode = Mode.IDLE;
    private boolean displayDirty;
    private int mistCursor;

    public Mode mode() { return getControllerBE().mode; }
    public int outputRate() { return getControllerBE().outputRate; }
    public MutableComponent modeLabel() {
        return Component.translatable("modernindustry.tooltip.vat.mode." + mode().name().toLowerCase(Locale.ROOT));
    }
    public MutableComponent rateLabel() {
        return Component.translatable("modernindustry.tooltip.vat.rate", outputRate());
    }

    private BlockPos controllerPos;
    private final List<BlockPos> poolMembers = new ArrayList<>();
    private final FluidTank inputTank = new FluidTank(CAPACITY_PER_BLOCK, this::isValidCoolingInput);
    private final FluidTank outputTank = new FluidTank(CAPACITY_PER_BLOCK, stack -> true);
    private final VatFluidHandler fluidHandler = new VatFluidHandler();

    private CoolingTier coolingTier = CoolingTier.NONE;
    private double coolingRateMbPerSec = 0.0;
    private double condenseAccumulator = 0.0;
    private int evalTimer = 0;
    private int poolWidth = 1;
    private int poolDepth = 1;
    private boolean needsPoolInit = true;

    public ReactionVatBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.controllerPos = worldPosition;
        this.poolMembers.add(worldPosition);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.REACTION_VAT.get(),
                (be, side) -> be.getFluidHandler());
    }

    public static FluidStack volatileStack(int amount) {
        Fluid fluid = ModFluids.VOLATILE_ELECTROLYTE.getSource();
        return new FluidStack(fluid, amount);
    }

    public static FluidStack syntheticStack(int amount) {
        Fluid fluid = ModFluids.SYNTHETIC_FUEL.getSource();
        return new FluidStack(fluid, amount);
    }

    public static FluidStack steamStack(int amount) {
        Fluid fluid = ModFluids.STEAM.getSource();
        return new FluidStack(fluid, amount);
    }

    private boolean isValidCoolingInput(FluidStack stack) {
        if (stack.isEmpty())
            return false;
        if (ModFluids.VOLATILE_ELECTROLYTE.is(stack.getFluid()) || ModFluids.STEAM.is(stack.getFluid())
                || ModFluids.SPENT_STEAM.is(stack.getFluid()))
            return true;
        return findCoolingRecipe(stack) != null;
    }

    private VatCoolingRecipe findCoolingRecipe(FluidStack input) {
        if (level == null || input.isEmpty())
            return null;
        List<RecipeHolder<VatCoolingRecipe>> recipes = level.getRecipeManager()
                .getAllRecipesFor(ModRecipeTypes.VAT_COOLING.getTypeAs());
        for (RecipeHolder<VatCoolingRecipe> holder : recipes) {
            if (!ModConfig.isRecipeEnabled(holder.id()))
                continue;
            VatCoolingRecipe recipe = holder.value();
            if (recipe.getFluidIngredients().isEmpty() || recipe.getFluidResults().isEmpty())
                continue;
            if (recipe.getFluidIngredients().get(0).ingredient().test(input))
                return recipe;
        }
        return null;
    }

    private static CoolingTier parseCoolingTier(String key) {
        return switch (key) {
            case "frost" -> CoolingTier.FROST;
            case "chilled" -> CoolingTier.CHILLED;
            case "air" -> CoolingTier.AIR;
            default -> CoolingTier.NONE;
        };
    }

    public IFluidHandler getFluidHandler() {
        return fluidHandler;
    }

    public boolean isController() {
        return controllerPos == null || controllerPos.equals(worldPosition);
    }

    public BlockPos getControllerPos() {
        return controllerPos != null ? controllerPos : worldPosition;
    }

    public ReactionVatBlockEntity getControllerBE() {
        if (level == null || isController() || !level.isLoaded(controllerPos))
            return this;
        if (level.getBlockEntity(controllerPos) instanceof ReactionVatBlockEntity vat
                && vat.isController() && vat.poolMembers.contains(worldPosition))
            return vat;
        return this;
    }

    public int getPoolSize() {
        return Math.max(1, poolMembers.size());
    }

    public int getPoolCapacityPerTank() {
        return getPoolSize() * CAPACITY_PER_BLOCK;
    }

    public FluidStack getInputFluid() {
        return getControllerBE().inputTank.getFluid();
    }

    public FluidStack getOutputFluid() {
        return getControllerBE().outputTank.getFluid();
    }

    public int getInputAmount() {
        return getControllerBE().inputTank.getFluidAmount();
    }

    public int getOutputAmount() {
        return getControllerBE().outputTank.getFluidAmount();
    }

    public int getSyntheticAmount() {
        FluidStack out = getOutputFluid();
        return FluidStack.isSameFluid(out, syntheticStack(1)) ? out.getAmount() : 0;
    }

    public CoolingTier getCoolingTier() {
        return getControllerBE().coolingTier;
    }

    public double getCoolingRateMbPerSec() {
        return getControllerBE().coolingRateMbPerSec;
    }

    public int getPoolWidth() {
        return getControllerBE().poolWidth;
    }

    public int getPoolDepth() {
        return getControllerBE().poolDepth;
    }

    public float getInputFillFraction() {
        ReactionVatBlockEntity c = getControllerBE();
        return Math.min(1.0f, c.inputTank.getFluidAmount() / (float) Math.max(1, c.getPoolCapacityPerTank()));
    }

    public float getOutputFillFraction() {
        ReactionVatBlockEntity c = getControllerBE();
        return Math.min(1.0f, c.outputTank.getFluidAmount() / (float) Math.max(1, c.getPoolCapacityPerTank()));
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null) return;
        if (level.isClientSide) {
            if (isController() && mode != Mode.IDLE && level.getGameTime() % 4 == 0) spawnSurfaceParticles();
            return;
        }

        if (needsPoolInit && evalTimer == 0)
            restoreMembership();
        if (!isController()) {
            if (needsPoolInit)
                evalTimer = (evalTimer + 1) % EVAL_INTERVAL_TICKS;
            return;
        }

        if (++evalTimer >= EVAL_INTERVAL_TICKS) {
            evalTimer = 0;
            evaluateEnvironment();
        }
        historyIndex = (historyIndex + 1) % outputHistory.length;
        int previousRate = outputRate;
        outputRate -= outputHistory[historyIndex];
        outputHistory[historyIndex] = 0;
        tickCondensing();
        if (outputRate == 0) mode = Mode.IDLE;
        displayDirty |= previousRate != outputRate;
        // A 64-member pool can have many independent pump actions in the same tick.
        if (displayDirty && level.getGameTime() % 4 == 0) {
            displayDirty = false;
            sendData();
        }
    }

    public void forceEvaluate() {
        if (level == null || level.isClientSide)
            return;
        getControllerBE().evaluateEnvironment();
    }

    private void tickCondensing() {
        if (coolingRateMbPerSec <= 0.0 || inputTank.getFluidAmount() <= 0)
            return;
        FluidStack inFluid = inputTank.getFluid();
        VatCoolingRecipe recipe = findCoolingRecipe(inFluid);
        if (recipe == null)
            return;
        if (coolingTier.ordinal() < parseCoolingTier(recipe.getMinCoolingTier()).ordinal())
            return;

        int inPerOp = Math.max(1, recipe.getFluidIngredients().get(0).amount());
        FluidStack outTemplate = recipe.getFluidResults().get(0);
        int outPerOp = Math.max(1, outTemplate.getAmount());
        int free = outputTank.getSpace();
        if (free < outPerOp)
            return;
        if (!outputTank.isEmpty() && !FluidStack.isSameFluidSameComponents(outputTank.getFluid(), outTemplate))
            return;

        if (inFluid.getAmount() < inPerOp)
            return;
        condenseAccumulator += (coolingRateMbPerSec * recipe.getRateFactor()) / 20.0;
        level.blockEntityChanged(worldPosition);
        int ops = (int) (condenseAccumulator / inPerOp);
        if (ops <= 0)
            return;
        ops = Math.min(ops, Math.min(inFluid.getAmount() / inPerOp, free / outPerOp));
        if (ops <= 0)
            return;
        condenseAccumulator -= ops * inPerOp;

        Mode next = Mode.COOLING;
        if ((ModFluids.STEAM.is(inFluid.getFluid()) || ModFluids.SPENT_STEAM.is(inFluid.getFluid()))
                && outTemplate.getFluid() == Fluids.WATER)
            next = Mode.CONDENSING;
        else if (ModFluids.VOLATILE_ELECTROLYTE.is(inFluid.getFluid())
                && ModFluids.SYNTHETIC_FUEL.is(outTemplate.getFluid()))
            next = Mode.SYNTHETIC;
        if (mode != next) {
            resetMeter();
            mode = next;
        }
        inputTank.drain(ops * inPerOp, IFluidHandler.FluidAction.EXECUTE);
        outputHistory[historyIndex] = outputTank.fill(outTemplate.copyWithAmount(ops * outPerOp),
                IFluidHandler.FluidAction.EXECUTE);
        outputRate += outputHistory[historyIndex];
        contentsChanged();
    }

    private void evaluateEnvironment() {
        if (level == null)
            return;

        CoolingTier prevCool = coolingTier;
        double prevRate = coolingRateMbPerSec;

        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos member : poolMembers) {
            minX = Math.min(minX, member.getX());
            maxX = Math.max(maxX, member.getX());
            minZ = Math.min(minZ, member.getZ());
            maxZ = Math.max(maxZ, member.getZ());
        }
        poolWidth = poolMembers.isEmpty() ? 1 : (maxX - minX + 1);
        poolDepth = poolMembers.isEmpty() ? 1 : (maxZ - minZ + 1);

        CoolingResult cooling = scanCoolingFans();
        coolingTier = cooling.bestTier;
        coolingRateMbPerSec = cooling.totalRateMbPerSec;

        if (prevCool != coolingTier || Math.abs(prevRate - coolingRateMbPerSec) > 0.01) {
            contentsChanged();
        }
    }

    private record CoolingResult(CoolingTier bestTier, double totalRateMbPerSec) {
    }

    private CoolingResult scanCoolingFans() {
        if (level == null)
            return new CoolingResult(CoolingTier.NONE, 0.0);

        double baseRate = ModConfig.clampCondenseRate(ModConfig.REACTION_VAT_BASE_CONDENSE_RATE.get());
        Set<BlockPos> countedFans = new HashSet<>();
        CoolingTier best = CoolingTier.NONE;
        double totalRate = 0.0;

        Direction[] scanDirs = new Direction[] {
                Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP
        };

        for (BlockPos member : poolMembers) {
            for (Direction dir : scanDirs) {
                int maxDist = dir == Direction.UP ? VERTICAL_FAN_RANGE : HORIZONTAL_FAN_RANGE;
                CoolingTier pathTier = CoolingTier.AIR;
                for (int dist = 1; dist <= maxDist; dist++) {
                    BlockPos checkPos = member.relative(dir, dist);
                    if (!level.isLoaded(checkPos))
                        break;
                    BlockEntity be = level.getBlockEntity(checkPos);
                    if (be instanceof EncasedFanBlockEntity fan) {
                        if (Math.abs(fan.getSpeed()) >= 0.01f
                                && fan.getAirFlowDirection() == dir.getOpposite()) {
                            CoolingTier tier = upgradeTierForAdjacentFloor(pathTier, checkPos.relative(dir.getOpposite()));
                            if (countedFans.add(checkPos)) {
                                double speedFactor = Math.min(4.0, Math.max(0.25, Math.abs(fan.getSpeed()) / 16.0));
                                totalRate += baseRate * tier.condenseMultiplier * speedFactor;
                            }
                            if (tier.ordinal() > best.ordinal())
                                best = tier;
                        }
                        break;
                    }

                    BlockState st = level.getBlockState(checkPos);
                    CoolingTier blockCooling = coolingTierForBlock(st);
                    if (blockCooling != null) {
                        if (blockCooling.ordinal() > pathTier.ordinal())
                            pathTier = blockCooling;
                        continue;
                    }
                    pathTier = upgradeTierForAdjacentFloor(pathTier, checkPos);
                    if (st.isSolidRender(level, checkPos))
                        break;
                }
            }
        }
        return new CoolingResult(best, totalRate);
    }

    private CoolingTier upgradeTierForAdjacentFloor(CoolingTier current, BlockPos streamPos) {
        if (level == null || !level.isLoaded(streamPos))
            return current;
        CoolingTier below = coolingTierForBlock(level.getBlockState(streamPos.below()));
        if (below != null && below.ordinal() > current.ordinal())
            return below;
        return current;
    }

    private static CoolingTier coolingTierForBlock(BlockState state) {
        if (state.is(ModTags.VAT_COOLANTS_FROST))
            return CoolingTier.FROST;
        if (state.is(ModTags.VAT_COOLANTS_CHILLED))
            return CoolingTier.CHILLED;
        return null;
    }

    private void resetMeter() {
        Arrays.fill(outputHistory, 0);
        outputRate = 0;
        mode = Mode.IDLE;
    }

    // Local to the client. Sample actual members, including L-shaped pools, with a
    // sublinear particle budget and no per-member particle packets from the server.
    private void spawnSurfaceParticles() {
        if (coolingTier == CoolingTier.NONE || outputRate <= 0 || poolMembers.isEmpty()) return;
        boolean steam = mode == Mode.CONDENSING;
        int tier = coolingTier.ordinal();
        int jets = steam ? Math.min(8, (int) Math.ceil(Math.sqrt(poolMembers.size()) * (tier + 1) / 4.0)) : 1;
        var random = level.random;
        for (int i = 0; i < jets; i++) {
            BlockPos p = poolMembers.get((mistCursor + i * poolMembers.size() / jets) % poolMembers.size());
            if (!level.isLoaded(p) || level.getBlockState(p.above()).isSolidRender(level, p.above())) continue;
            double x = p.getX() + .2 + random.nextDouble() * .6;
            double z = p.getZ() + .2 + random.nextDouble() * .6;
            double y = p.getY() + .93;
            if (steam) {
                level.addParticle(ParticleTypes.CLOUD, x, y, z, 0, .025 + tier * .014, 0);
                if (tier >= 2)
                    level.addParticle(ParticleTypes.WHITE_SMOKE, x, y + .09, z, .006, .04 + tier * .01, -.006);
            }
            if (!steam || tier == 3 && i == 0)
                level.addParticle(tier == 3 ? ParticleTypes.SNOWFLAKE : ParticleTypes.CLOUD, x, y, z, 0, .025, 0);
        }
        mistCursor = (mistCursor + 1) % poolMembers.size();
    }

    private void resizeTanksToPool() {
        int cap = isController() ? getPoolCapacityPerTank() : CAPACITY_PER_BLOCK;
        // A full pool can shrink. Keep the excess drainable but never accept a refill
        // above the new limit. FluidTank.setCapacity itself does not discard contents.
        inputTank.setCapacity(cap);
        outputTank.setCapacity(cap);
    }

    private static ReactionVatBlockEntity loadedVat(Level level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof ReactionVatBlockEntity vat
                && !vat.isRemoved() ? vat : null;
    }

    private boolean hasWholePool() {
        for (BlockPos pos : poolMembers) {
            ReactionVatBlockEntity member = loadedVat(level, pos);
            if (member == null || !member.getControllerPos().equals(worldPosition))
                return false;
        }
        return true;
    }

    // A neighbor may have been broken while this chunk was unloaded. Never
    // manufacture a second controller while its chunk is still unavailable.
    private void restoreMembership() {
        if (!isController()) {
            if (level instanceof ServerLevel server && inputTank.isEmpty() && outputTank.isEmpty()) {
                var transfer = VatTransfers.in(server).claim(controllerPos, worldPosition);
                if (transfer != null) {
                    inputTank.setFluid(transfer.input());
                    outputTank.setFluid(transfer.output());
                    becomeStandalone();
                    return;
                }
            }
            if (!level.isLoaded(controllerPos))
                return;
            needsPoolInit = false;
            if (getControllerBE() == this)
                becomeStandalone();
            return;
        }
        for (BlockPos member : poolMembers)
            if (!level.isLoaded(member))
                return;
        needsPoolInit = false;
        if (!hasWholePool()) {
            repartition(null);
            return;
        }
        refreshWallStates(level, poolMembers);
        evaluateEnvironment();
    }

    private void becomeStandalone() {
        controllerPos = worldPosition;
        poolMembers.clear();
        poolMembers.add(worldPosition);
        rebuildAroundPlace(level, worldPosition);
    }

    public static void rebuildAroundPlace(Level level, BlockPos placedPos) {
        ReactionVatBlockEntity placed = loadedVat(level, placedPos);
        if (placed == null || !placed.isController() || placed.getPoolSize() != 1)
            return;

        int maxPool = ModConfig.clampMaxPoolBlocks(ModConfig.REACTION_VAT_MAX_POOL_BLOCKS.get());
        List<BlockPos> members = new ArrayList<>(placed.poolMembers);
        FluidStack mergedIn = placed.inputTank.getFluid().copy();
        FluidStack mergedOut = placed.outputTank.getFluid().copy();

        // Take complete pools only. Flood-filling across a closed wall or stopping
        // partway through a neighbor's membership can orphan its controller.
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos neighbor = placedPos.relative(dir);
            if (members.contains(neighbor))
                continue;
            ReactionVatBlockEntity vat = loadedVat(level, neighbor);
            if (vat == null)
                continue;
            ReactionVatBlockEntity candidate = vat.getControllerBE();
            int size = members.size() + candidate.getPoolSize();
            if (!candidate.isController() || size > maxPool || !candidate.hasWholePool())
                continue;
            FluidStack input = candidate.inputTank.getFluid();
            FluidStack output = candidate.outputTank.getFluid();
            int capacity = size * CAPACITY_PER_BLOCK;
            if (!canCombine(mergedIn, input, capacity) || !canCombine(mergedOut, output, capacity))
                continue;

            members.addAll(candidate.poolMembers);
            mergedIn = combineStacks(mergedIn, input);
            mergedOut = combineStacks(mergedOut, output);
        }

        members.sort(POOL_ORDER);
        assignPool(level, members, mergedIn, mergedOut);
    }

    private static boolean canCombine(FluidStack a, FluidStack b, int capacity) {
        return (long) a.getAmount() + b.getAmount() <= capacity
                && (a.isEmpty() || b.isEmpty() || FluidStack.isSameFluidSameComponents(a, b));
    }

    private static FluidStack combineStacks(FluidStack a, FluidStack b) {
        return a.isEmpty() ? b.copy() : a.copyWithAmount(a.getAmount() + b.getAmount());
    }

    public static void handleRemove(Level level, BlockPos removedPos) {
        ReactionVatBlockEntity removed = loadedVat(level, removedPos);
        if (removed == null)
            return;
        ReactionVatBlockEntity controller = removed.getControllerBE();
        if (controller.isController() && controller.poolMembers.size() > 1)
            controller.repartition(removedPos);
    }

    private void repartition(BlockPos removedPos) {
        // Only repartition this controller's members. A vat across a closed
        // boundary owns its own tanks, even when it touches the removed block.
        Set<BlockPos> remaining = new HashSet<>();
        for (BlockPos pos : poolMembers) {
            if (pos.equals(removedPos))
                continue;
            ReactionVatBlockEntity vat = loadedVat(level, pos);
            if (vat != null && vat.getControllerPos().equals(worldPosition))
                remaining.add(pos);
        }
        if (remaining.isEmpty() && worldPosition.equals(removedPos) && level instanceof ServerLevel server
                && (!inputTank.isEmpty() || !outputTank.isEmpty())) {
            for (BlockPos member : poolMembers) {
                if (!level.isLoaded(member)) {
                    VatTransfers.in(server).defer(worldPosition, member, inputTank.getFluid(), outputTank.getFluid());
                    return;
                }
            }
        }
        int count = remaining.size();
        FluidStack input = inputTank.getFluid().copy();
        FluidStack output = outputTank.getFluid().copy();
        while (!remaining.isEmpty()) {
            List<BlockPos> group = takeConnected(remaining);
            int size = group.size();
            int inShare = (int) ((long) input.getAmount() * size / count);
            int outShare = (int) ((long) output.getAmount() * size / count);
            assignPool(level, group, input.copyWithAmount(inShare), output.copyWithAmount(outShare));
            input.shrink(inShare);
            output.shrink(outShare);
            count -= size;
        }
    }

    private static List<BlockPos> takeConnected(Set<BlockPos> remaining) {
        List<BlockPos> group = new ArrayList<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        BlockPos first = java.util.Collections.min(remaining, POOL_ORDER);
        remaining.remove(first);
        queue.add(first);
        while (!queue.isEmpty()) {
            BlockPos current = queue.removeFirst();
            group.add(current);
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos next = current.relative(dir);
                if (remaining.remove(next))
                    queue.addLast(next);
            }
        }
        group.sort(POOL_ORDER);
        return group;
    }

    private static void assignPool(Level level, List<BlockPos> members, FluidStack inStack, FluidStack outStack) {
        BlockPos controller = members.getFirst();
        List<ReactionVatBlockEntity> vats = new ArrayList<>(members.size());
        for (BlockPos pos : members) {
            ReactionVatBlockEntity vat = loadedVat(level, pos);
            if (vat == null)
                return;
            vats.add(vat);
        }
        // Publish capabilities only after every member has switched ownership.
        for (ReactionVatBlockEntity vat : vats) {
            vat.resetMeter();
            vat.controllerPos = controller;
            vat.poolMembers.clear();
            vat.poolMembers.addAll(members);
            vat.needsPoolInit = false;
            vat.resizeTanksToPool();
            if (vat.isController()) {
                vat.inputTank.setFluid(inStack);
                vat.outputTank.setFluid(outStack);
            } else {
                vat.inputTank.setFluid(FluidStack.EMPTY);
                vat.outputTank.setFluid(FluidStack.EMPTY);
                vat.coolingTier = CoolingTier.NONE;
                vat.coolingRateMbPerSec = 0.0;
                vat.condenseAccumulator = 0.0;
            }
        }
        vats.getFirst().evaluateEnvironment();
        for (ReactionVatBlockEntity vat : vats) {
            vat.setChanged();
            vat.invalidateCapabilities();
            vat.sendData();
        }
        refreshWallStates(level, members);
    }

    private static void refreshWallStates(Level level, List<BlockPos> members) {
        Set<BlockPos> memberSet = new HashSet<>(members);
        for (BlockPos pos : members) {
            if (!level.isLoaded(pos))
                continue;
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof ReactionVatBlock))
                continue;
            BlockState updated = state;
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                updated = updated.setValue(ReactionVatBlock.wallProperty(dir), !memberSet.contains(pos.relative(dir)));
            }
            if (updated != state)
                level.setBlock(pos, updated, 3);
        }
    }

    public String getCoolingKey() {
        return "modernindustry.tooltip.power.cooling." + getCoolingTier().key;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        ReactionVatBlockEntity c = getControllerBE();
        tooltip.add(Component.literal("    ")
                .append(Component.translatable("modernindustry.tooltip.vat.header",
                        c.poolWidth, c.poolDepth, c.getPoolSize()))
                .withStyle(ChatFormatting.WHITE));
        tooltip.add(Component.literal("    ").append(c.modeLabel()).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("    ").append(c.rateLabel()).withStyle(ChatFormatting.WHITE));
        FluidStack in = c.inputTank.getFluid();
        tooltip.add(Component.literal("    ")
                .append(Component.translatable("modernindustry.tooltip.vat.input_fluid",
                        in.isEmpty() ? Component.translatable("modernindustry.tooltip.machine.empty") : in.getHoverName(),
                        in.getAmount(), c.getPoolCapacityPerTank()))
                .withStyle(ChatFormatting.GOLD));
        FluidStack out = c.outputTank.getFluid();
        tooltip.add(Component.literal("    ")
                .append(Component.translatable("modernindustry.tooltip.vat.output_fluid",
                        out.isEmpty() ? Component.translatable("modernindustry.tooltip.machine.empty") : out.getHoverName(),
                        out.getAmount(), c.getPoolCapacityPerTank()))
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("    ")
                .append(Component.translatable("modernindustry.tooltip.vat.cooling"))
                .append(Component.literal(" "))
                .append(Component.translatable(c.getCoolingKey()))
                .withStyle(c.coolingTier == CoolingTier.NONE ? ChatFormatting.GRAY : ChatFormatting.AQUA));
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("Controller", NbtUtils.writeBlockPos(getControllerPos()));
        ListTag membersTag = new ListTag();
        for (BlockPos m : poolMembers) {
            CompoundTag entry = new CompoundTag();
            entry.put("P", NbtUtils.writeBlockPos(m));
            membersTag.add(entry);
        }
        tag.put("Members", membersTag);
        tag.put("InputTank", inputTank.writeToNBT(registries, new CompoundTag()));
        tag.put("OutputTank", outputTank.writeToNBT(registries, new CompoundTag()));
        if (clientPacket) {
            tag.putString("VatMode", mode.name());
            tag.putInt("OutputRate", outputRate);
        }
        tag.putString("Cooling", coolingTier.name());
        tag.putDouble("CoolRate", coolingRateMbPerSec);
        tag.putDouble("CondAcc", condenseAccumulator);
        tag.putInt("PoolW", poolWidth);
        tag.putInt("PoolD", poolDepth);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        controllerPos = NbtUtils.readBlockPos(tag, "Controller").orElse(worldPosition);
        poolMembers.clear();
        if (tag.contains("Members", Tag.TAG_LIST)) {
            ListTag list = tag.getList("Members", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size() && poolMembers.size() < 64; i++)
                NbtUtils.readBlockPos(list.getCompound(i), "P")
                        .filter(pos -> pos.getY() == worldPosition.getY() && !poolMembers.contains(pos))
                        .ifPresent(poolMembers::add);
        }
        if (poolMembers.isEmpty())
            poolMembers.add(worldPosition);
        resizeTanksToPool();
        if (tag.contains("InputTank"))
            inputTank.readFromNBT(registries, tag.getCompound("InputTank"));
        if (tag.contains("OutputTank"))
            outputTank.readFromNBT(registries, tag.getCompound("OutputTank"));
        else if (tag.contains("FuelTank"))
            outputTank.readFromNBT(registries, tag.getCompound("FuelTank"));
        try {
            coolingTier = CoolingTier.valueOf(tag.getString("Cooling"));
        } catch (IllegalArgumentException ignored) {
            coolingTier = CoolingTier.NONE;
        }
        coolingRateMbPerSec = Math.max(0, tag.getDouble("CoolRate"));
        if (!Double.isFinite(coolingRateMbPerSec))
            coolingRateMbPerSec = 0;
        condenseAccumulator = Math.max(0, tag.getDouble("CondAcc"));
        if (!Double.isFinite(condenseAccumulator))
            condenseAccumulator = 0;
        poolWidth = Math.max(1, tag.getInt("PoolW"));
        poolDepth = Math.max(1, tag.getInt("PoolD"));
        resetMeter();
        if (clientPacket) {
            for (Mode candidate : Mode.values())
                if (candidate.name().equals(tag.getString("VatMode"))) mode = candidate;
            outputRate = Math.max(0, tag.getInt("OutputRate"));
        }
        needsPoolInit = !clientPacket;
        evalTimer = 0;
    }

    // Keep ports tied to their own block even when a pipe has cached this
    // handler through a controller change. Unavailable controllers fail closed.
    private final class VatFluidHandler implements IFluidHandler {
        private ReactionVatBlockEntity owner() {
            if (isRemoved())
                return null;
            ReactionVatBlockEntity vat = getControllerBE();
            return vat.isController() ? vat : null;
        }

        @Override
        public int getTanks() {
            return 2;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            ReactionVatBlockEntity vat = owner();
            if (vat == null)
                return FluidStack.EMPTY;
            return tank == 0 ? vat.inputTank.getFluid() : vat.outputTank.getFluid();
        }

        @Override
        public int getTankCapacity(int tank) {
            ReactionVatBlockEntity vat = owner();
            if (vat == null)
                return 0;
            FluidTank storage = tank == 0 ? vat.inputTank : vat.outputTank;
            return Math.max(storage.getCapacity(), storage.getFluidAmount());
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            ReactionVatBlockEntity vat = owner();
            return vat != null && (tank == 0 ? vat.isValidCoolingInput(stack) : tank == 1);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            ReactionVatBlockEntity vat = owner();
            if (vat == null || resource.isEmpty())
                return 0;
            FluidTank tank = vat.isValidCoolingInput(resource) ? vat.inputTank : vat.outputTank;
            if (tank.getSpace() <= 0)
                return 0;
            int filled = tank.fill(resource, action);
            if (filled > 0 && action.execute())
                vat.contentsChanged();
            return filled;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            ReactionVatBlockEntity vat = owner();
            if (vat == null || resource.isEmpty())
                return FluidStack.EMPTY;
            FluidStack drained = vat.outputTank.drain(resource, action);
            if (drained.isEmpty())
                drained = vat.inputTank.drain(resource, action);
            if (!drained.isEmpty() && action.execute())
                vat.contentsChanged();
            return drained;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            ReactionVatBlockEntity vat = owner();
            if (vat == null || maxDrain <= 0)
                return FluidStack.EMPTY;
            FluidStack drained = vat.outputTank.drain(maxDrain, action);
            if (drained.isEmpty())
                drained = vat.inputTank.drain(maxDrain, action);
            if (!drained.isEmpty() && action.execute())
                vat.contentsChanged();
            return drained;
        }
    }

    private void contentsChanged() {
        setChanged();
        displayDirty = true;
    }
}
