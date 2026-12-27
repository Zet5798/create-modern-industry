package com.zet.modernindustry.machine;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.simibubi.create.foundation.fluid.SmartFluidTank;
import com.simibubi.create.foundation.item.SmartInventory;
import com.simibubi.create.foundation.utility.CreateLang;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.machine.recipe.AbstractIndustrialRecipe;
import com.zet.modernindustry.registry.ModRecipeTypes;

import net.createmod.catnip.lang.Lang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;

/**
 * Base block entity for overhead Create contraption actors.
 *
 * <p>Unlike a standalone furnace box, actors own <b>zero hidden item slots</b>.
 * They inspect and act directly on Create's {@link BasinBlockEntity} 2 blocks
 * below ({@code worldPosition.below(2)}) — and the Hydraulic Press also hooks
 * Create's {@code Belt} and {@code Depot} via {@code BeltProcessingBehaviour}.
 * Optional local fluid tanks are strictly for overhead manifolds (e.g.
 * Electrolyzer's top gas outlets) or small side buffers (Press / Assembler).</p>
 */
public abstract class IndustrialMachineBlockEntity extends KineticBlockEntity {

    protected static final float BASE_WORK_PER_TICK = 1.0f;
    protected static final float MAX_WORK_PER_TICK = 512.0f;
    protected static final int PERIODIC_SYNC_TICKS = 10;

    public enum MachineStatus {
        NO_WORKSPACE("tooltip.machine.status.no_workspace", ChatFormatting.RED),
        IDLE("tooltip.machine.status.idle", ChatFormatting.GRAY),
        RUNNING("tooltip.machine.status.running", ChatFormatting.GREEN),
        NO_POWER("tooltip.machine.status.no_power", ChatFormatting.GOLD),
        OVERSTRESSED("tooltip.machine.status.overstressed", ChatFormatting.RED),
        OUTPUT_FULL("tooltip.machine.status.output_full", ChatFormatting.RED),
        SPEED_DISABLED("tooltip.machine.status.speed_disabled", ChatFormatting.GOLD);

        public final String translationKey;
        public final ChatFormatting color;

        MachineStatus(String translationKey, ChatFormatting color) {
            this.translationKey = translationKey;
            this.color = color;
        }
    }

    protected List<SmartFluidTank> inputTankHandlers;
    protected List<SmartFluidTank> outputTankHandlers;
    protected final MachineFluidHandler fluidHandler;
    protected final MachineFluidInputs fluidInputs = new MachineFluidInputs(this::setChanged);

    protected float workDone;
    protected int workRequired;

    @Nullable
    protected ResourceLocation activeRecipeId;
    @Nullable
    protected AbstractIndustrialRecipe activeRecipe;

    protected boolean canProgress = true;
    protected boolean workspacePresent;
    protected boolean beltModeActive;

    /** Synced display items for overhead actors (e.g. ore/ingot dangling on Electrorefining chain). */
    protected ItemStack activeDisplayInput = ItemStack.EMPTY;
    protected ItemStack activeDisplayOutput = ItemStack.EMPTY;

    /** Client-only Ponder preview override so Ponder scenes animate live without ticking recipes. */
    private boolean ponderPreviewActive;
    private float ponderPreviewProgress = -1.0f;
    private ItemStack ponderDisplayInput = ItemStack.EMPTY;
    private ItemStack ponderDisplayOutput = ItemStack.EMPTY;

    private int ticksSinceSync;
    private boolean lastSyncedCanProgress = true;
    private boolean lastSyncedOverStressed;
    private float lastSyncedSpeed;
    private int lastSyncedWorkRequired;
    private boolean lastSyncedWorkspace;
    protected int machineSoundCooldown;

    protected IndustrialMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        fluidHandler = new MachineFluidHandler();
    }

    // --------------------------------------------------------------------
    // Configuration hooks (override with constants)
    // --------------------------------------------------------------------

    protected int inputTankCount() {
        return 0;
    }

    protected int outputTankCount() {
        return 0;
    }

    protected int inputTankCapacity() {
        return 1000;
    }

    protected int outputTankCapacity() {
        return 4000;
    }

    public boolean hasLocalInputTanks() {
        return inputTankHandlers != null && !inputTankHandlers.isEmpty();
    }

    @Nullable
    protected ModRecipeTypes getRecipeType() {
        return null;
    }

    protected float machineSpeedMultiplier() {
        return 1.0f;
    }

    protected String getInputTankLabelKey(int tank) {
        return "tooltip.machine.tank_role.fluid_in";
    }

    protected String getOutputTankLabelKey(int tank) {
        return "tooltip.machine.tank_role.fluid_out";
    }

    protected String getWorkspaceWarningKey() {
        return "tooltip.actor.no_basin";
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        inputTankHandlers = new ArrayList<>();
        outputTankHandlers = new ArrayList<>();
        addTankBehaviours(behaviours, true, inputTankCount(), inputTankCapacity(), inputTankHandlers);
        addTankBehaviours(behaviours, false, outputTankCount(), outputTankCapacity(), outputTankHandlers);
    }

    private void addTankBehaviours(List<BlockEntityBehaviour> behaviours, boolean input, int count, int capacity,
            List<SmartFluidTank> handlers) {
        for (int i = 0; i < count; i++) {
            String name = (input ? "modernindustry_input_tank_" : "modernindustry_output_tank_") + i;
            BehaviourType<SmartFluidTankBehaviour> type = new BehaviourType<>(name);
            SmartFluidTankBehaviour behaviour = new SmartFluidTankBehaviour(type, this, 1, capacity, false);
            if (input) {
                behaviour.allowInsertion().forbidExtraction();
            } else {
                behaviour.forbidInsertion().allowExtraction();
            }
            behaviours.add(behaviour);
            handlers.add(behaviour.getPrimaryHandler());
        }
    }

    // --------------------------------------------------------------------
    // Workspace helpers (Create Basin 2 blocks below)
    // --------------------------------------------------------------------

    @Nullable
    public BasinBlockEntity getBasinBelow() {
        if (level == null)
            return null;
        BlockEntity be = level.getBlockEntity(worldPosition.below(2));
        return be instanceof BasinBlockEntity basin ? basin : null;
    }

    public boolean hasBasinBelow() {
        return getBasinBelow() != null;
    }

    /** Override true on actors that also accept fluid from their own buffer tank. */
    protected boolean acceptsLocalInputFluid() {
        return false;
    }

    /** Override true on actors that split outputs into local output tanks (Electrolyzer). */
    protected boolean routesOutputFluidsLocally(FluidStack stack) {
        return false;
    }

    protected boolean isOutputTankAllowed(int tankIndex, FluidStack stack) {
        return true;
    }

    // --------------------------------------------------------------------
    // Ticking / work / sync
    // --------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        if (level == null)
            return;
        if (level.isClientSide) {
            tickClient();
            return;
        }
        tickServer();
        accumulateWork();
        tickMachineSound();
        syncIfNeeded();
    }

    protected void tickClient() {
        if (ponderPreviewActive || !isActivelyProcessing())
            return;
        float rate = getWorkRate();
        if (rate <= 0.0f)
            return;
        workDone = Math.min(workRequired, workDone + rate);
        spawnProcessingParticles();
    }

    /** Client-side particle effect hook while actively operating over the workspace below. */
    protected void spawnProcessingParticles() {
    }

    protected void syncIfNeeded() {
        boolean speedChanged = Math.abs(getSpeed() - lastSyncedSpeed) > 0.01f;
        boolean stateChanged = canProgress != lastSyncedCanProgress
                || isOverStressed() != lastSyncedOverStressed
                || workRequired != lastSyncedWorkRequired
                || workspacePresent != lastSyncedWorkspace
                || speedChanged;
        if (stateChanged) {
            markAndSync();
            return;
        }
        if (isActivelyProcessing()) {
            ticksSinceSync++;
            if (ticksSinceSync >= PERIODIC_SYNC_TICKS)
                markAndSync();
        } else {
            ticksSinceSync = 0;
        }
    }

    protected void markAndSync() {
        ticksSinceSync = 0;
        lastSyncedCanProgress = canProgress;
        lastSyncedOverStressed = isOverStressed();
        lastSyncedSpeed = getSpeed();
        lastSyncedWorkRequired = workRequired;
        lastSyncedWorkspace = workspacePresent;
        sendData();
    }

    protected SoundEvent getMachineSound() {
        return SoundEvents.GRINDSTONE_USE;
    }

    protected float getMachineSoundPitch() {
        return 0.9f + Mth.clamp(Math.abs(getSpeed()) / 128.0f, 0.0f, 0.4f);
    }

    protected void tickMachineSound() {
        if (machineSoundCooldown > 0)
            machineSoundCooldown--;
        if (!isActivelyProcessing()) {
            machineSoundCooldown = 0;
            return;
        }
        if (machineSoundCooldown > 0)
            return;
        machineSoundCooldown = 20;
        double volume = ModConfig.clampSoundVolume(ModConfig.SOUND_VOLUME.get());
        if (volume <= 0.0)
            return;
        level.playSound(null, worldPosition.below(), getMachineSound(), SoundSource.BLOCKS,
                (float) volume, getMachineSoundPitch());
    }

    public boolean isActivelyProcessing() {
        if (ponderPreviewActive)
            return true;
        return workRequired > 0
                && canProgress
                && !isOverStressed()
                && Math.abs(getSpeed()) >= 0.01f
                && getWorkRate() > 0.0f;
    }

    public MachineStatus getMachineStatus() {
        if (ponderPreviewActive)
            return MachineStatus.RUNNING;
        if (!workspacePresent && !hasBasinBelow() && !beltModeActive)
            return MachineStatus.NO_WORKSPACE;
        if (workRequired <= 0)
            return MachineStatus.IDLE;
        if (isOverStressed())
            return MachineStatus.OVERSTRESSED;
        if (Math.abs(getSpeed()) < 0.01f)
            return MachineStatus.NO_POWER;
        if (!canProgress)
            return MachineStatus.OUTPUT_FULL;
        if (getWorkRate() <= 0.0f)
            return MachineStatus.SPEED_DISABLED;
        return MachineStatus.RUNNING;
    }

    public String getStatusTranslationKey() {
        return getMachineStatus().translationKey;
    }

    @Nullable
    public String getWorkspaceWarningTranslationKey() {
        return (!workspacePresent && !hasBasinBelow() && !beltModeActive) ? getWorkspaceWarningKey() : null;
    }

    public void setPonderPreview(boolean active, float progress) {
        this.ponderPreviewActive = active;
        this.ponderPreviewProgress = Mth.clamp(progress, 0.0f, 1.0f);
    }

    public void setPonderDisplayItems(ItemStack input, ItemStack output) {
        this.ponderDisplayInput = input.copy();
        this.ponderDisplayOutput = output.copy();
    }

    public void clearPonderPreview() {
        this.ponderPreviewActive = false;
        this.ponderPreviewProgress = -1.0f;
        this.ponderDisplayInput = ItemStack.EMPTY;
        this.ponderDisplayOutput = ItemStack.EMPTY;
    }

    public boolean isPonderPreviewActive() {
        return ponderPreviewActive;
    }

    public ItemStack getActiveDisplayInput() {
        return ponderPreviewActive && !ponderDisplayInput.isEmpty() ? ponderDisplayInput : activeDisplayInput;
    }

    public ItemStack getActiveDisplayOutput() {
        return ponderPreviewActive && !ponderDisplayOutput.isEmpty() ? ponderDisplayOutput : activeDisplayOutput;
    }

    public float getWorkProgress() {
        if (ponderPreviewActive && ponderPreviewProgress >= 0.0f)
            return ponderPreviewProgress;
        return workRequired <= 0 ? 0 : Mth.clamp(workDone / workRequired, 0, 1);
    }

    // --------------------------------------------------------------------
    // Default Basin processing loop
    // --------------------------------------------------------------------

    protected void tickServer() {
        if (beltModeActive)
            return;
        BasinBlockEntity basin = getBasinBelow();
        workspacePresent = basin != null;
        if (basin == null) {
            clearActiveRecipe();
            return;
        }
        ModRecipeTypes type = getRecipeType();
        if (type == null) {
            clearActiveRecipe();
            return;
        }
        RecipeHolder<AbstractIndustrialRecipe> holder = findBasinRecipe(type, basin);
        if (holder == null) {
            clearActiveRecipe();
            return;
        }

        AbstractIndustrialRecipe recipe = holder.value();
        boolean changed = !holder.id().equals(activeRecipeId);
        if (changed) {
            activeRecipeId = holder.id();
            workDone = 0;
        }
        activeRecipe = recipe;
        workRequired = recipe.getWorkRequired();
        canProgress = canAcceptBasinOutputs(basin, recipe);
        updateDisplayItemsForRecipe(recipe);
        if (changed)
            markAndSync();
    }

    protected void updateDisplayItemsForRecipe(AbstractIndustrialRecipe recipe) {
        ItemStack in = recipe.getItemIngredients().isEmpty()
                ? ItemStack.EMPTY
                : (recipe.getItemIngredients().get(0).getItems().length > 0
                        ? recipe.getItemIngredients().get(0).getItems()[0].copy()
                        : ItemStack.EMPTY);
        List<ItemStack> outs = getEffectiveItemResults(recipe);
        ItemStack out = outs.isEmpty() ? ItemStack.EMPTY : outs.get(0).copy();
        if (!ItemStack.matches(in, activeDisplayInput) || !ItemStack.matches(out, activeDisplayOutput)) {
            activeDisplayInput = in;
            activeDisplayOutput = out;
        }
    }

    protected void clearActiveRecipe() {
        if (activeRecipeId != null || workRequired != 0 || workDone != 0 || !canProgress
                || !activeDisplayInput.isEmpty() || !activeDisplayOutput.isEmpty()) {
            activeRecipeId = null;
            activeRecipe = null;
            workRequired = 0;
            workDone = 0;
            canProgress = true;
            activeDisplayInput = ItemStack.EMPTY;
            activeDisplayOutput = ItemStack.EMPTY;
            markAndSync();
        }
    }

    protected void accumulateWork() {
        if (beltModeActive || !isActivelyProcessing())
            return;
        float rate = getWorkRate();
        if (rate <= 0)
            return;
        workDone += rate;
        if (workDone >= workRequired) {
            workDone = 0;
            onWorkComplete();
            markAndSync();
        }
    }

    public float getWorkRate() {
        float normalized = Math.abs(getSpeed()) / 16.0f;
        float multiplier = (float) ModConfig.effectiveSpeedMultiplier(machineSpeedMultiplier());
        return Mth.clamp(normalized * multiplier * BASE_WORK_PER_TICK, 0.0f, MAX_WORK_PER_TICK);
    }

    protected void onWorkComplete() {
        BasinBlockEntity basin = getBasinBelow();
        AbstractIndustrialRecipe recipe = activeRecipe;
        if (basin == null || recipe == null)
            return;
        if (!canAcceptBasinOutputs(basin, recipe)
                || !recipe.matches(new RecipeWrapper(basin.getInputInventory()), level))
            return;
        // A neighbour can reject or shorten a drain even after a successful simulation.
        // Consume items only when every fluid was received and the outputs still fit.
        List<IFluidHandler> sources = recipe.getFluidIngredients().isEmpty()
                ? List.of() : gatherInputFluidHandlers(basin);
        if (!fluidInputs.consume(sources, recipe.getFluidIngredients(),
                () -> canAcceptBasinOutputs(basin, recipe) && consumeBasinItems(basin, recipe)))
            return;
        emitBasinOutputs(basin, recipe);
        basin.notifyChangeOfContents();
        setChanged();
    }

    @Nullable
    protected RecipeHolder<AbstractIndustrialRecipe> findBasinRecipe(ModRecipeTypes type, BasinBlockEntity basin) {
        SmartInventory inv = basin.getInputInventory();
        RecipeWrapper wrapper = new RecipeWrapper(inv);
        List<RecipeHolder<AbstractIndustrialRecipe>> all = level.getRecipeManager()
                .getAllRecipesFor(type.getTypeAs());
        RecipeHolder<AbstractIndustrialRecipe> best = null;
        List<IFluidHandler> sources = null;
        int bestScore = -1;
        for (RecipeHolder<AbstractIndustrialRecipe> holder : all) {
            if (!ModConfig.isRecipeEnabled(holder.id()))
                continue;
            AbstractIndustrialRecipe recipe = holder.value();
            if (!recipe.matches(wrapper, level))
                continue;
            if (!meetsHeatRequirement(basin, recipe.getHeatRequirement()))
                continue;
            if (!recipe.getFluidIngredients().isEmpty()) {
                if (sources == null)
                    sources = gatherInputFluidHandlers(basin);
                if (!fluidInputs.canSupply(sources, recipe.getFluidIngredients()))
                    continue;
            }
            int score = recipe.getItemIngredients().size() * 10 + recipe.getFluidIngredients().size()
                    + recipe.getHeatRequirement().ordinal() * 5;
            if (score > bestScore) {
                best = holder;
                bestScore = score;
            }
        }
        return best;
    }

    protected boolean meetsHeatRequirement(BasinBlockEntity basin,
            AbstractIndustrialRecipe.HeatRequirement req) {
        if (req == AbstractIndustrialRecipe.HeatRequirement.NONE || level == null)
            return true;
        HeatLevel heat = BlazeBurnerBlock.getHeatLevelOf(level.getBlockState(basin.getBlockPos().below()));
        return switch (req) {
            case NONE -> true;
            case HEATED -> heat.isAtLeast(HeatLevel.KINDLED);
            case SUPERHEATED -> heat.isAtLeast(HeatLevel.SEETHING);
        };
    }

    protected List<IFluidHandler> gatherInputFluidHandlers(BasinBlockEntity basin) {
        List<IFluidHandler> pool = new ArrayList<>();
        if (acceptsLocalInputFluid() && inputTankHandlers != null)
            pool.addAll(inputTankHandlers);
        SmartFluidTankBehaviour basinInput = basin.getTanks().getFirst();
        if (basinInput != null && basinInput.getCapability() != null)
            pool.add(basinInput.getCapability());
        return pool;
    }

    protected boolean consumeBasinItems(BasinBlockEntity basin, AbstractIndustrialRecipe recipe) {
        List<Ingredient> ingredients = recipe.getItemIngredients();
        if (ingredients.isEmpty())
            return true;
        SmartInventory inv = basin.getInputInventory();
        int slots = inv.getSlots();
        int[] remaining = new int[slots];
        int[] toConsume = new int[slots];
        for (int s = 0; s < slots; s++)
            remaining[s] = inv.getStackInSlot(s).getCount();

        for (Ingredient ing : ingredients) {
            boolean matched = false;
            for (int s = 0; s < slots; s++) {
                if (remaining[s] <= 0)
                    continue;
                ItemStack stack = inv.getStackInSlot(s);
                if (!stack.isEmpty() && ing.test(stack)) {
                    remaining[s]--;
                    toConsume[s]++;
                    matched = true;
                    break;
                }
            }
            if (!matched)
                return false;
        }

        for (int s = 0; s < slots; s++) {
            if (toConsume[s] <= 0)
                continue;
            ItemStack stack = inv.getStackInSlot(s);
            stack.shrink(toConsume[s]);
            inv.setStackInSlot(s, stack.isEmpty() ? ItemStack.EMPTY : stack);
        }
        return true;
    }

    protected List<ItemStack> getEffectiveItemResults(AbstractIndustrialRecipe recipe) {
        return recipe.getItemResults();
    }

    protected List<Float> getEffectiveItemChances(AbstractIndustrialRecipe recipe) {
        return recipe.getItemChances();
    }

    protected List<FluidStack> getEffectiveFluidResults(AbstractIndustrialRecipe recipe) {
        return recipe.getFluidResults();
    }

    protected boolean canAcceptBasinOutputs(BasinBlockEntity basin, AbstractIndustrialRecipe recipe) {
        List<ItemStack> items = getEffectiveItemResults(recipe).stream().map(ItemStack::copy).toList();
        List<FluidStack> allFluids = getEffectiveFluidResults(recipe);
        List<FluidStack> localFluids = new ArrayList<>();
        List<FluidStack> basinFluids = new ArrayList<>();
        for (FluidStack f : allFluids) {
            if (routesOutputFluidsLocally(f))
                localFluids.add(f.copy());
            else
                basinFluids.add(f.copy());
        }
        if (!canFitLocalFluidOutputs(localFluids))
            return false;
        return basin.acceptOutputs(items, basinFluids, true);
    }

    protected boolean canFitLocalFluidOutputs(List<FluidStack> results) {
        if (results.isEmpty())
            return true;
        if (outputTankHandlers.isEmpty())
            return false;
        List<FluidStack> projected = new ArrayList<>();
        for (SmartFluidTank tank : outputTankHandlers)
            projected.add(tank.getFluid().copy());
        for (FluidStack result : results) {
            int remaining = result.getAmount();
            for (int i = 0; i < outputTankHandlers.size() && remaining > 0; i++) {
                if (!isOutputTankAllowed(i, result))
                    continue;
                FluidStack current = projected.get(i);
                int cap = outputTankHandlers.get(i).getCapacity();
                if (!current.isEmpty() && !FluidStack.isSameFluidSameComponents(current, result))
                    continue;
                int space = cap - current.getAmount();
                if (space <= 0)
                    continue;
                int put = Math.min(space, remaining);
                if (current.isEmpty()) {
                    FluidStack stored = result.copy();
                    stored.setAmount(put);
                    projected.set(i, stored);
                } else {
                    current.setAmount(current.getAmount() + put);
                }
                remaining -= put;
            }
            if (remaining > 0)
                return false;
        }
        return true;
    }

    protected void emitBasinOutputs(BasinBlockEntity basin, AbstractIndustrialRecipe recipe) {
        var random = level != null ? level.random : null;
        List<ItemStack> items = AbstractIndustrialRecipe.rollItemOutputs(
                getEffectiveItemResults(recipe), getEffectiveItemChances(recipe), random);
        List<FluidStack> rolledFluids = AbstractIndustrialRecipe.rollFluidOutputs(
                getEffectiveFluidResults(recipe), recipe.getFluidChances(), random);
        List<FluidStack> basinFluids = new ArrayList<>();
        for (FluidStack result : rolledFluids) {
            if (routesOutputFluidsLocally(result)) {
                FluidStack remaining = result.copy();
                for (int i = 0; i < outputTankHandlers.size() && !remaining.isEmpty(); i++) {
                    if (!isOutputTankAllowed(i, remaining))
                        continue;
                    int filled = outputTankHandlers.get(i).fill(remaining, FluidAction.EXECUTE);
                    remaining.shrink(filled);
                }
            } else {
                basinFluids.add(result.copy());
            }
        }
        basin.acceptOutputs(items, basinFluids, false);
    }

    // --------------------------------------------------------------------
    // Capabilities / accessors
    // --------------------------------------------------------------------

    public IFluidHandler getFluidHandler() {
        return fluidHandler;
    }

    @Nullable
    public IFluidHandler getFluidHandler(@Nullable Direction side) {
        return fluidHandler;
    }

    @Nullable
    public SmartFluidTank getInputTank(int index) {
        if (inputTankHandlers == null || index < 0 || index >= inputTankHandlers.size())
            return null;
        return inputTankHandlers.get(index);
    }

    @Nullable
    public SmartFluidTank getOutputTank(int index) {
        if (outputTankHandlers == null || index < 0 || index >= outputTankHandlers.size())
            return null;
        return outputTankHandlers.get(index);
    }

    // --------------------------------------------------------------------
    // Goggles
    // --------------------------------------------------------------------

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);

        MachineStatus status = getMachineStatus();
        Lang.builder(ModernIndustry.MODID)
                .translate("tooltip.machine.status")
                .space()
                .add(Lang.builder(ModernIndustry.MODID).translate(status.translationKey).style(status.color))
                .forGoggles(tooltip);

        String warn = getWorkspaceWarningTranslationKey();
        if (warn != null) {
            Lang.builder(ModernIndustry.MODID)
                    .translate(warn)
                    .style(ChatFormatting.RED)
                    .forGoggles(tooltip, 1);
        }

        if (workRequired > 0) {
            Lang.builder(ModernIndustry.MODID)
                    .translate("tooltip.machine.progress")
                    .space()
                    .add(CreateLang.number(Math.round(getWorkProgress() * 100.0)))
                    .text(" %")
                    .forGoggles(tooltip);
        }

        for (int i = 0; i < inputTankHandlers.size(); i++)
            addTankTooltip(tooltip, getInputTankLabelKey(i), inputTankHandlers.get(i));
        for (int i = 0; i < outputTankHandlers.size(); i++)
            addTankTooltip(tooltip, getOutputTankLabelKey(i), outputTankHandlers.get(i));

        return true;
    }

    private void addTankTooltip(List<Component> tooltip, String roleKey, SmartFluidTank tank) {
        FluidStack fluid = tank.getFluid();
        if (fluid.isEmpty()) {
            Lang.builder(ModernIndustry.MODID)
                    .translate(roleKey)
                    .text(": ")
                    .add(Lang.builder(ModernIndustry.MODID).translate("tooltip.machine.empty"))
                    .style(ChatFormatting.DARK_GRAY)
                    .forGoggles(tooltip, 1);
            return;
        }
        Lang.builder(ModernIndustry.MODID)
                .translate(roleKey)
                .text(": ")
                .add(fluid.getHoverName().copy().withStyle(ChatFormatting.GRAY))
                .space()
                .add(CreateLang.number(fluid.getAmount()))
                .text(" / ")
                .add(CreateLang.number(tank.getCapacity()))
                .text(" mB")
                .forGoggles(tooltip, 1);
    }

    // --------------------------------------------------------------------
    // NBT
    // --------------------------------------------------------------------

    @Override
    protected void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(compound, registries, clientPacket);
        if (!clientPacket)
            fluidInputs.write(compound, registries);
        compound.putFloat("WorkDone", workDone);
        compound.putInt("WorkRequired", workRequired);
        compound.putBoolean("CanProgress", canProgress);
        compound.putBoolean("WorkspacePresent", workspacePresent);
        compound.putBoolean("BeltModeActive", beltModeActive);
        if (activeRecipeId != null)
            compound.putString("ActiveRecipe", activeRecipeId.toString());
        if (!activeDisplayInput.isEmpty())
            compound.put("DisplayInput", activeDisplayInput.saveOptional(registries));
        if (!activeDisplayOutput.isEmpty())
            compound.put("DisplayOutput", activeDisplayOutput.saveOptional(registries));
    }

    @Override
    protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(compound, registries, clientPacket);
        if (!clientPacket)
            fluidInputs.read(compound, registries);
        workDone = compound.getFloat("WorkDone");
        workRequired = compound.getInt("WorkRequired");
        canProgress = !compound.contains("CanProgress") || compound.getBoolean("CanProgress");
        workspacePresent = compound.getBoolean("WorkspacePresent");
        beltModeActive = compound.getBoolean("BeltModeActive");
        activeRecipeId = compound.contains("ActiveRecipe")
                ? ResourceLocation.tryParse(compound.getString("ActiveRecipe"))
                : null;
        activeDisplayInput = compound.contains("DisplayInput")
                ? ItemStack.parseOptional(registries, compound.getCompound("DisplayInput"))
                : ItemStack.EMPTY;
        activeDisplayOutput = compound.contains("DisplayOutput")
                ? ItemStack.parseOptional(registries, compound.getCompound("DisplayOutput"))
                : ItemStack.EMPTY;
        activeRecipe = null;
        lastSyncedCanProgress = canProgress;
        lastSyncedOverStressed = isOverStressed();
        lastSyncedSpeed = getSpeed();
        lastSyncedWorkRequired = workRequired;
        lastSyncedWorkspace = workspacePresent;
    }

    // --------------------------------------------------------------------
    // Fluid handler wrappers
    // --------------------------------------------------------------------

    protected static class SubsetFluidHandler implements IFluidHandler {

        private final List<SmartFluidTank> tanks;
        private final boolean allowFill;
        private final boolean allowDrain;

        public SubsetFluidHandler(List<SmartFluidTank> tanks, boolean allowFill, boolean allowDrain) {
            this.tanks = tanks;
            this.allowFill = allowFill;
            this.allowDrain = allowDrain;
        }

        @Override
        public int getTanks() {
            return tanks.size();
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return tank >= 0 && tank < tanks.size() ? tanks.get(tank).getFluid() : FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return tank >= 0 && tank < tanks.size() ? tanks.get(tank).getCapacity() : 0;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return allowFill && tank >= 0 && tank < tanks.size() && tanks.get(tank).isFluidValid(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (!allowFill || resource.isEmpty())
                return 0;
            FluidStack remaining = resource.copy();
            int filledTotal = 0;
            for (SmartFluidTank tank : tanks) {
                if (remaining.isEmpty())
                    break;
                int filled = tank.fill(remaining, action);
                if (filled > 0) {
                    filledTotal += filled;
                    remaining.shrink(filled);
                }
            }
            return filledTotal;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (!allowDrain || resource.isEmpty())
                return FluidStack.EMPTY;
            FluidStack remaining = resource.copy();
            FluidStack drainedTotal = FluidStack.EMPTY;
            for (SmartFluidTank tank : tanks) {
                if (remaining.isEmpty())
                    break;
                FluidStack drained = tank.drain(remaining, action);
                if (!drained.isEmpty()) {
                    if (drainedTotal.isEmpty())
                        drainedTotal = drained.copy();
                    else
                        drainedTotal.grow(drained.getAmount());
                    remaining.shrink(drained.getAmount());
                }
            }
            return drainedTotal;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (!allowDrain || maxDrain <= 0)
                return FluidStack.EMPTY;
            FluidStack drainedTotal = FluidStack.EMPTY;
            int remaining = maxDrain;
            for (SmartFluidTank tank : tanks) {
                if (remaining <= 0)
                    break;
                FluidStack content = tank.getFluid();
                if (content.isEmpty())
                    continue;
                if (!drainedTotal.isEmpty() && !FluidStack.isSameFluidSameComponents(drainedTotal, content))
                    continue;
                FluidStack drained = tank.drain(remaining, action);
                if (!drained.isEmpty()) {
                    if (drainedTotal.isEmpty())
                        drainedTotal = drained.copy();
                    else
                        drainedTotal.grow(drained.getAmount());
                    remaining -= drained.getAmount();
                }
            }
            return drainedTotal;
        }
    }

    protected class MachineFluidHandler implements IFluidHandler {

        private SmartFluidTank tankAt(int index) {
            if (index < inputTankHandlers.size())
                return inputTankHandlers.get(index);
            int out = index - inputTankHandlers.size();
            if (out < outputTankHandlers.size())
                return outputTankHandlers.get(out);
            return null;
        }

        @Override
        public int getTanks() {
            return inputTankHandlers.size() + outputTankHandlers.size();
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            SmartFluidTank handler = tankAt(tank);
            return handler == null ? FluidStack.EMPTY : handler.getFluid();
        }

        @Override
        public int getTankCapacity(int tank) {
            SmartFluidTank handler = tankAt(tank);
            return handler == null ? 0 : handler.getCapacity();
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return tank >= 0 && tank < inputTankHandlers.size() && inputTankHandlers.get(tank).isFluidValid(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty())
                return 0;
            FluidStack remaining = resource.copy();
            int filledTotal = 0;
            for (SmartFluidTank tank : inputTankHandlers) {
                if (remaining.isEmpty())
                    break;
                int filled = tank.fill(remaining, action);
                if (filled > 0) {
                    filledTotal += filled;
                    remaining.shrink(filled);
                }
            }
            return filledTotal;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty())
                return FluidStack.EMPTY;
            FluidStack remaining = resource.copy();
            FluidStack drainedTotal = FluidStack.EMPTY;
            for (SmartFluidTank tank : outputTankHandlers) {
                if (remaining.isEmpty())
                    break;
                FluidStack drained = tank.drain(remaining, action);
                if (!drained.isEmpty()) {
                    if (drainedTotal.isEmpty())
                        drainedTotal = drained.copy();
                    else
                        drainedTotal.grow(drained.getAmount());
                    remaining.shrink(drained.getAmount());
                }
            }
            return drainedTotal;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (maxDrain <= 0)
                return FluidStack.EMPTY;
            FluidStack drainedTotal = FluidStack.EMPTY;
            int remaining = maxDrain;
            for (SmartFluidTank tank : outputTankHandlers) {
                if (remaining <= 0)
                    break;
                FluidStack content = tank.getFluid();
                if (content.isEmpty())
                    continue;
                if (!drainedTotal.isEmpty() && !FluidStack.isSameFluidSameComponents(drainedTotal, content))
                    continue;
                FluidStack drained = tank.drain(remaining, action);
                if (!drained.isEmpty()) {
                    if (drainedTotal.isEmpty())
                        drainedTotal = drained.copy();
                    else
                        drainedTotal.grow(drained.getAmount());
                    remaining -= drained.getAmount();
                }
            }
            return drainedTotal;
        }
    }
}
