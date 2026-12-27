package com.zet.modernindustry.machine.hydraulicpress;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import javax.annotation.Nullable;

import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour.ProcessingResult;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.fluid.SmartFluidTank;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.machine.IndustrialMachineBlockEntity;
import com.zet.modernindustry.machine.recipe.AbstractIndustrialRecipe;
import com.zet.modernindustry.registry.ModBlockEntities;
import com.zet.modernindustry.registry.ModRecipeTypes;

import net.createmod.catnip.lang.Lang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Overhead Hydraulic Press: operates 2 blocks above a Create {@code Belt},
 * {@code Depot} (via {@link BeltProcessingBehaviour}), OR {@code Basin}
 * (multi-item forging such as 2x refined plates -> gear blank).
 *
 * <p>Fluid intake checks its own 1000 mB pressure cylinder first and then any
 * fluid tank adjacent on {@code NORTH/SOUTH/EAST/WEST/UP} so connecting a
 * pipe or tank on any non-DOWN face works effortlessly. Automatically clears
 * stuck belt state if an item is removed or fluid runs dry, and reports clear
 * diagnostic warnings in Engineer's Goggles.</p>
 */
public class HydraulicPressBlockEntity extends IndustrialMachineBlockEntity {

    public static final int BUFFER_CAPACITY = 1000;
    private static final int BELT_STALE_TICKS = 4;
    private static final Direction[] SUPPLY_FACES = {
            Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP
    };

    private final BlockPos[] supplyPositions = new BlockPos[SUPPLY_FACES.length];
    private final BlockPos workspacePos;
    // A Depot offers its held stack every tick, including the result of our last stroke.
    // Keep an identity reference only while that same stack is still on the Depot.
    private ItemStack finishedDepotItem = ItemStack.EMPTY;
    private boolean restoreDepotItem;
    @Nullable
    private String lastSentDiagnostic;
    protected BeltProcessingBehaviour beltProcessing;
    private int beltIdleTicks = 0;
    @Nullable
    private String beltDiagnosticKey = null;

    public HydraulicPressBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        workspacePos = pos.below(2);
        for (int i = 0; i < SUPPLY_FACES.length; i++)
            supplyPositions[i] = pos.relative(SUPPLY_FACES[i]);
    }

    @Override
    protected int inputTankCount() {
        return 1;
    }

    @Override
    protected int inputTankCapacity() {
        return BUFFER_CAPACITY;
    }

    @Override
    protected boolean acceptsLocalInputFluid() {
        return true;
    }

    @Override
    protected ModRecipeTypes getRecipeType() {
        return ModRecipeTypes.HYDRAULIC_PRESS;
    }

    @Override
    protected float machineSpeedMultiplier() {
        return (float) ModConfig.HYDRAULIC_PRESS_SPEED_MULTIPLIER.get().doubleValue();
    }

    @Override
    protected String getInputTankLabelKey(int tank) {
        return "tooltip.machine.tank_role.pressure_in";
    }

    @Override
    protected String getWorkspaceWarningKey() {
        return "tooltip.actor.no_press_workspace";
    }

    @Nullable
    public String getBeltDiagnosticKey() {
        return beltDiagnosticKey;
    }

    @Override
    protected SoundEvent getMachineSound() {
        return SoundEvents.PISTON_EXTEND;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        beltProcessing = new BeltProcessingBehaviour(this)
                .whenItemEnters(this::onItemReceived)
                .whileItemHeld(this::whenItemHeld);
        behaviours.add(beltProcessing);
    }

    @Override
    public String getWorkspaceWarningTranslationKey() {
        if (level != null && workspacePresent && !hasBasinBelow()
                && BeltProcessingBehaviour.isBlocked(level, workspacePos))
            return "tooltip.press.blocked";
        return super.getWorkspaceWarningTranslationKey();
    }

    @Override
    protected void tickServer() {
        var workspace = level.getBlockEntity(workspacePos);
        boolean depot = workspace instanceof DepotBlockEntity;
        if (depot || workspace instanceof BeltBlockEntity) {
            workspacePresent = true;
            ItemStack held = depot ? ((DepotBlockEntity) workspace).getHeldItem() : ItemStack.EMPTY;
            isFinishedDepotItem(held);
            if ((depot && held.isEmpty()) || BeltProcessingBehaviour.isBlocked(level, workspacePos)
                    || ++beltIdleTicks > BELT_STALE_TICKS) {
                beltDiagnosticKey = null;
                releaseBeltMode();
            }
            return;
        }

        // Do not carry unfinished Depot work into a Basin or wait for a callback
        // from a block that no longer exists.
        isFinishedDepotItem(ItemStack.EMPTY);
        beltDiagnosticKey = null;
        if (beltModeActive)
            releaseBeltMode();
        super.tickServer();
    }

    private boolean isFinishedDepotItem(ItemStack held) {
        if (restoreDepotItem) {
            restoreDepotItem = false;
            if (ItemStack.matches(finishedDepotItem, held))
                finishedDepotItem = held;
        }
        if (finishedDepotItem != ItemStack.EMPTY && (held.isEmpty() || held != finishedDepotItem)) {
            finishedDepotItem = ItemStack.EMPTY;
            setChanged();
        }
        return !finishedDepotItem.isEmpty();
    }

    @Override
    protected void syncIfNeeded() {
        if (!Objects.equals(lastSentDiagnostic, beltDiagnosticKey))
            markAndSync();
        else
            super.syncIfNeeded();
    }

    @Override
    protected void markAndSync() {
        lastSentDiagnostic = beltDiagnosticKey;
        super.markAndSync();
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (clientPacket && beltDiagnosticKey != null)
            tag.putString("PressDiagnostic", beltDiagnosticKey);
        if (!clientPacket && !finishedDepotItem.isEmpty())
            tag.put("FinishedDepotItem", finishedDepotItem.saveOptional(registries));
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (clientPacket) {
            beltDiagnosticKey = tag.contains("PressDiagnostic") ? tag.getString("PressDiagnostic") : null;
        } else {
            finishedDepotItem = ItemStack.parseOptional(registries, tag.getCompound("FinishedDepotItem"));
            restoreDepotItem = !finishedDepotItem.isEmpty();
        }
    }

    @Override
    protected List<IFluidHandler> gatherInputFluidHandlers(com.simibubi.create.content.processing.basin.BasinBlockEntity basin) {
        List<IFluidHandler> pool = gatherPressFluidHandlers();
        var basinInput = basin.getTanks().getFirst();
        if (basinInput != null && basinInput.getCapability() != null)
            pool.add(basinInput.getCapability());
        return pool;
    }

    private List<IFluidHandler> gatherPressFluidHandlers() {
        List<IFluidHandler> pool = new ArrayList<>();
        SmartFluidTank local = getInputTank(0);
        if (local != null)
            pool.add(local);
        if (level != null) {
            for (int i = 0; i < SUPPLY_FACES.length; i++) {
                BlockPos neighbour = supplyPositions[i];
                if (!level.isLoaded(neighbour))
                    continue;
                IFluidHandler adj = level.getCapability(Capabilities.FluidHandler.BLOCK,
                        neighbour, SUPPLY_FACES[i].getOpposite());
                if (adj != null && adj != fluidHandler)
                    pool.add(adj);
            }
        }
        return pool;
    }

    @Override
    protected void spawnProcessingParticles() {
        if (level == null || getWorkProgress() < 0.6f || level.random.nextInt(3) != 0)
            return;
        double x = worldPosition.getX() + 0.5 + (level.random.nextDouble() - 0.5) * 0.3;
        double y = worldPosition.getY() - 1.05;
        double z = worldPosition.getZ() + 0.5 + (level.random.nextDouble() - 0.5) * 0.3;
        level.addParticle(ParticleTypes.CLOUD, x, y, z, 0, 0.02, 0);
    }

    // --------------------------------------------------------------------
    // Belt / Depot processing (Create BeltProcessingBehaviour)
    // --------------------------------------------------------------------

    private ProcessingResult onItemReceived(TransportedItemStack transported,
            TransportedItemStackHandlerBehaviour handler) {
        if (level == null || level.isClientSide)
            return ProcessingResult.PASS;
        beltIdleTicks = 0;
        if (isFinishedDepotItem(transported.stack)) {
            beltDiagnosticKey = "tooltip.press.finished";
            return ProcessingResult.PASS;
        }

        List<IFluidHandler> sources = gatherPressFluidHandlers();
        RecipeHolder<AbstractIndustrialRecipe> holder = findSingleItemBeltRecipe(transported.stack, sources);
        if (holder == null) {
            if (beltModeActive)
                releaseBeltMode();
            return ProcessingResult.PASS;
        }

        beginBeltRecipe(transported, holder);
        return ProcessingResult.HOLD;
    }

    private void beginBeltRecipe(TransportedItemStack transported, RecipeHolder<AbstractIndustrialRecipe> holder) {
        beltDiagnosticKey = null;
        if (!beltModeActive || !holder.id().equals(activeRecipeId)) {
            beltModeActive = true;
            workspacePresent = true;
            activeRecipeId = holder.id();
            activeRecipe = holder.value();
            workRequired = holder.value().getWorkRequired();
            workDone = 0;
            canProgress = true;
            activeDisplayInput = transported.stack.copyWithCount(1);
            activeDisplayOutput = holder.value().getItemResults().isEmpty()
                    ? ItemStack.EMPTY
                    : holder.value().getItemResults().get(0).copy();
            markAndSync();
        }
    }

    private ProcessingResult whenItemHeld(TransportedItemStack transported,
            TransportedItemStackHandlerBehaviour handler) {
        if (level == null || level.isClientSide)
            return ProcessingResult.PASS;
        if (BeltProcessingBehaviour.isBlocked(level, workspacePos)) {
            releaseBeltMode();
            return ProcessingResult.PASS;
        }
        beltIdleTicks = 0;

        List<IFluidHandler> sources = gatherPressFluidHandlers();
        RecipeHolder<AbstractIndustrialRecipe> holder = findSingleItemBeltRecipe(transported.stack, sources);
        if (holder == null) {
            releaseBeltMode();
            return ProcessingResult.PASS;
        }

        AbstractIndustrialRecipe recipe = holder.value();
        beginBeltRecipe(transported, holder);

        if (isOverStressed() || Math.abs(getSpeed()) < 0.01f || getWorkRate() <= 0.0f) {
            return ProcessingResult.HOLD;
        }

        workDone += getWorkRate();
        if (workDone < workRequired)
            return ProcessingResult.HOLD;

        if (!fluidInputs.consume(sources, recipe.getFluidIngredients(),
                () -> recipe.getItemIngredients().get(0).test(transported.stack))) {
            beltDiagnosticKey = "tooltip.press.no_fluid";
            releaseBeltMode();
            return ProcessingResult.PASS;
        }

        List<ItemStack> rolled = AbstractIndustrialRecipe.rollItemOutputs(
                recipe.getItemResults(), recipe.getItemChances(), level.random);
        // Merge identical rolled items (e.g. guaranteed ingot + bonus chance) into one Belt/Depot stack.
        List<ItemStack> merged = new ArrayList<>();
        for (ItemStack stack : rolled) {
            boolean combined = false;
            for (ItemStack existing : merged) {
                if (ItemStack.isSameItemSameComponents(existing, stack)
                        && existing.getCount() + stack.getCount() <= existing.getMaxStackSize()) {
                    existing.grow(stack.getCount());
                    combined = true;
                    break;
                }
            }
            if (!combined)
                merged.add(stack.copy());
        }
        List<TransportedItemStack> outStacks = merged.stream().map(stack -> {
            TransportedItemStack copy = transported.getSimilar();
            copy.stack = stack;
            return copy;
        }).toList();
        if (transported.stack.getCount() <= 1) {
            if (!outStacks.isEmpty()) {
                handler.handleProcessingOnItem(transported, TransportedResult.convertTo(outStacks));
                if (level.getBlockEntity(workspacePos) instanceof DepotBlockEntity depot) {
                    finishedDepotItem = depot.getHeldItem();
                    beltDiagnosticKey = "tooltip.press.finished";
                    setChanged();
                }
            }
            playPressImpactSound();
            releaseBeltMode();
            return outStacks.isEmpty() ? ProcessingResult.REMOVE : ProcessingResult.PASS;
        } else {
            TransportedItemStack remaining = transported.copy();
            remaining.stack.shrink(1);
            handler.handleProcessingOnItem(transported,
                    TransportedResult.convertToAndLeaveHeld(outStacks, remaining));
            playPressImpactSound();
            workDone = 0;
            markAndSync();
            return ProcessingResult.HOLD;
        }
    }

    private void playPressImpactSound() {
        double volume = ModConfig.clampSoundVolume(ModConfig.SOUND_VOLUME.get());
        if (level != null && volume > 0.0) {
            level.playSound(null, worldPosition.below(), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS,
                    (float) (volume * 0.45), 1.35f);
        }
    }

    private void releaseBeltMode() {
        beltModeActive = false;
        beltIdleTicks = 0;
        clearActiveRecipe();
    }

    @Nullable
    private RecipeHolder<AbstractIndustrialRecipe> findSingleItemBeltRecipe(ItemStack stack, List<IFluidHandler> sources) {
        if (level == null || stack.isEmpty())
            return null;
        boolean basinOnly = false;
        boolean itemMatches = false;
        boolean hasFluid = false;
        boolean hasMatchingFluid = false;
        RecipeHolder<AbstractIndustrialRecipe> fallback = null;
        List<RecipeHolder<AbstractIndustrialRecipe>> all = level.getRecipeManager()
                .getAllRecipesFor(ModRecipeTypes.HYDRAULIC_PRESS.getTypeAs());
        for (RecipeHolder<AbstractIndustrialRecipe> holder : all) {
            if (!ModConfig.isRecipeEnabled(holder.id()))
                continue;
            AbstractIndustrialRecipe recipe = holder.value();
            var items = recipe.getItemIngredients();
            if (items.size() != 1 || recipe.getItemResults().isEmpty() || !recipe.getFluidResults().isEmpty()
                    || recipe.getHeatRequirement() != AbstractIndustrialRecipe.HeatRequirement.NONE) {
                for (var item : items)
                    if (item.test(stack))
                        basinOnly = true;
                continue;
            }
            if (!items.getFirst().test(stack))
                continue;
            itemMatches = true;
            var fluids = recipe.getFluidIngredients();
            if (fluidInputs.canSupply(sources, fluids)) {
                // Water and oxygen can both match a plain ingot. The cylinder
                // selected by the player takes priority over an adjacent tank.
                if (fluids.isEmpty() || fluids.getFirst().ingredient().test(getInputTank(0).getFluid()))
                    return holder;
                fallback = holder;
                continue;
            }
            for (var source : sources) {
                for (int t = 0; t < source.getTanks(); t++) {
                    var fluid = source.getFluidInTank(t);
                    if (fluid.isEmpty())
                        continue;
                    hasFluid = true;
                    for (var req : fluids)
                        if (req.ingredient().test(fluid))
                            hasMatchingFluid = true;
                }
            }
        }
        if (fallback != null)
            return fallback;
        if (!itemMatches)
            beltDiagnosticKey = basinOnly ? "tooltip.press.basin_only" : "tooltip.press.no_recipe";
        else if (!hasFluid)
            beltDiagnosticKey = "tooltip.press.no_fluid";
        else
            beltDiagnosticKey = hasMatchingFluid ? "tooltip.press.insufficient" : "tooltip.press.wrong_fluid";
        return null;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        boolean shown = super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        if (beltDiagnosticKey != null && !isActivelyProcessing()) {
            Lang.builder(ModernIndustry.MODID)
                    .translate(beltDiagnosticKey)
                    .style(ChatFormatting.GOLD)
                    .forGoggles(tooltip, 1);
        }
        return shown;
    }

    @Override
    public IFluidHandler getFluidHandler(@Nullable Direction side) {
        if (side == Direction.DOWN)
            return null;
        return fluidHandler;
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.HYDRAULIC_PRESS.get(),
                (be, context) -> be.getFluidHandler(context));
    }
}
