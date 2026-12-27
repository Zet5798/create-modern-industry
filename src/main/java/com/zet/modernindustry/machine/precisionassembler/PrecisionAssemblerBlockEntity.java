package com.zet.modernindustry.machine.precisionassembler;

import javax.annotation.Nullable;

import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.machine.IndustrialMachineBlockEntity;
import com.zet.modernindustry.machine.recipe.AbstractIndustrialRecipe;
import com.zet.modernindustry.registry.ModBlockEntities;
import com.zet.modernindustry.registry.ModRecipeTypes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Overhead Precision Assembler Gantry: zero hidden item slots. Sits 2 blocks
 * above a Create {@code Basin} holding Refined Plate + Gear + Electron Tube,
 * drawing Hydrogen from either its glazed buffer (1000 mB) OR the
 * Basin's input tank.
 */
public class PrecisionAssemblerBlockEntity extends IndustrialMachineBlockEntity implements AssemblerMotion.Workpiece {

    public static final int HYDROGEN_BUFFER_CAPACITY = 1000;

    // These are display samples, never inventory. Rebuild them from the Basin
    // after loading and send them only in the machine's existing update packet.
    private final BlockPos workPos;
    private final int[] matchedSlots = new int[AssemblerMotion.MAX_PARTS];
    private ItemStack second = ItemStack.EMPTY;
    private ItemStack third = ItemStack.EMPTY;
    private boolean samplesChanged;

    public PrecisionAssemblerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        workPos = worldPosition.below(2);
    }

    @Override
    public ItemStack getAssemblyPart(int index) {
        return switch (index) {
            case 0 -> getActiveDisplayInput();
            case 1 -> second;
            case 2 -> third;
            default -> ItemStack.EMPTY;
        };
    }

    public float assemblyProgress(float partialTick) {
        if (isPonderPreviewActive() || !isActivelyProcessing() || workRequired <= 0)
            return getWorkProgress();
        return Math.min(1f, (workDone + getWorkRate() * partialTick) / workRequired);
    }

    @Override
    protected void updateDisplayItemsForRecipe(AbstractIndustrialRecipe recipe) {
        if (level == null || !(level.getBlockEntity(workPos) instanceof BasinBlockEntity basin))
            return;
        var inventory = basin.getInputInventory();
        var ingredients = recipe.getItemIngredients();
        // Mirror consumeBasinItems' ingredient order, including repeated slots.
        // Tag alternatives must show the exact metal and components in the Basin.
        for (int i = 0; i < matchedSlots.length; i++) {
            matchedSlots[i] = -1;
            ItemStack picked = ItemStack.EMPTY;
            if (i < ingredients.size()) {
                for (int slot = 0; slot < inventory.getSlots(); slot++) {
                    var candidate = inventory.getStackInSlot(slot);
                    if (candidate.isEmpty() || !ingredients.get(i).test(candidate))
                        continue;
                    int available = candidate.getCount();
                    for (int earlier = 0; earlier < i; earlier++)
                        if (matchedSlots[earlier] == slot)
                            available--;
                    if (available > 0) {
                        matchedSlots[i] = slot;
                        picked = candidate;
                        break;
                    }
                }
            }
            if (!ItemStack.isSameItemSameComponents(getAssemblyPart(i), picked)) {
                samplesChanged = true;
                switch (i) {
                    case 0 -> activeDisplayInput = picked.copyWithCount(1);
                    case 1 -> second = picked.copyWithCount(1);
                    case 2 -> third = picked.copyWithCount(1);
                }
            }
        }
        var results = getEffectiveItemResults(recipe);
        var output = results.isEmpty() ? ItemStack.EMPTY : results.getFirst();
        if (!ItemStack.matches(activeDisplayOutput, output)) {
            activeDisplayOutput = output.copy();
            samplesChanged = true;
        }
    }

    @Override
    protected void markAndSync() {
        samplesChanged = false;
        super.markAndSync();
    }

    @Override
    protected void syncIfNeeded() {
        if (samplesChanged)
            markAndSync();
        else
            super.syncIfNeeded();
    }

    @Override
    protected void clearActiveRecipe() {
        second = third = ItemStack.EMPTY;
        super.clearActiveRecipe();
    }

    public void previewAssembly(ItemStack base, ItemStack insert, ItemStack cap, ItemStack result) {
        setPonderDisplayItems(base, result);
        second = insert.copy();
        third = cap.copy();
        setPonderPreview(true, 0);
    }

    @Override
    public void clearPonderPreview() {
        second = third = ItemStack.EMPTY;
        super.clearPonderPreview();
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (clientPacket) {
            if (!second.isEmpty())
                tag.put("AssemblySecond", second.saveOptional(registries));
            if (!third.isEmpty())
                tag.put("AssemblyThird", third.saveOptional(registries));
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        second = clientPacket && tag.contains("AssemblySecond")
                ? ItemStack.parseOptional(registries, tag.getCompound("AssemblySecond")) : ItemStack.EMPTY;
        third = clientPacket && tag.contains("AssemblyThird")
                ? ItemStack.parseOptional(registries, tag.getCompound("AssemblyThird")) : ItemStack.EMPTY;
    }

    @Override
    protected int inputTankCount() {
        return 1;
    }

    @Override
    protected int inputTankCapacity() {
        return HYDROGEN_BUFFER_CAPACITY;
    }

    @Override
    protected boolean acceptsLocalInputFluid() {
        return true;
    }

    @Override
    protected ModRecipeTypes getRecipeType() {
        return ModRecipeTypes.PRECISION_ASSEMBLER;
    }

    @Override
    protected float machineSpeedMultiplier() {
        return (float) ModConfig.PRECISION_ASSEMBLER_SPEED_MULTIPLIER.get().doubleValue();
    }

    @Override
    protected String getInputTankLabelKey(int tank) {
        return "tooltip.machine.tank_role.hydrogen_in";
    }

    @Override
    protected SoundEvent getMachineSound() {
        return SoundEvents.SMITHING_TABLE_USE;
    }

    @Override
    protected void spawnProcessingParticles() {
        float impact = workRequired * AssemblerMotion.JOIN;
        if (level == null || workDone < impact || workDone - getWorkRate() >= impact)
            return;
        for (int i = 0; i < 5; i++)
            level.addParticle(ParticleTypes.CRIT, worldPosition.getX() + .5, worldPosition.getY() - .56,
                    worldPosition.getZ() + .5, (level.random.nextDouble() - .5) * .3, .08,
                    (level.random.nextDouble() - .5) * .3);
    }

    @Override
    public IFluidHandler getFluidHandler(@Nullable Direction side) {
        if (side == Direction.DOWN)
            return null;
        return fluidHandler;
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.PRECISION_ASSEMBLER.get(),
                (be, context) -> be.getFluidHandler(context));
    }
}
