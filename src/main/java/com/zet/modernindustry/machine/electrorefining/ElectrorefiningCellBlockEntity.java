package com.zet.modernindustry.machine.electrorefining;

import java.util.ArrayList;
import java.util.List;

import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.machine.IndustrialMachineBlockEntity;
import com.zet.modernindustry.machine.recipe.AbstractIndustrialRecipe;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModRecipeTypes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/**
 * Overhead Electrorefining Hoist: zero hidden slots, zero internal tanks.
 * Sits 2 blocks above a Create {@code Basin}, visibly unspooling a chain and
 * copper cradle holding crushed raw ore down into the Water or Caustic bath,
 * sparking while submerged, and hoisting pure ingots back up.
 */
public class ElectrorefiningCellBlockEntity extends IndustrialMachineBlockEntity {

    public ElectrorefiningCellBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected ModRecipeTypes getRecipeType() {
        return ModRecipeTypes.ELECTROREFINING;
    }

    @Override
    protected float machineSpeedMultiplier() {
        return (float) ModConfig.ELECTROREFINING_SPEED_MULTIPLIER.get().doubleValue();
    }

    @Override
    protected SoundEvent getMachineSound() {
        return SoundEvents.BUBBLE_COLUMN_BUBBLE_POP;
    }

    @Override
    protected void spawnProcessingParticles() {
        if (level == null)
            return;
        float p = getWorkProgress();
        if (p < 0.28f || p > 0.74f)
            return;
        double x = worldPosition.getX() + 0.5 + (level.random.nextDouble() - 0.5) * 0.35;
        double y = worldPosition.getY() - 1.32;
        double z = worldPosition.getZ() + 0.5 + (level.random.nextDouble() - 0.5) * 0.35;
        level.addParticle(level.random.nextBoolean() ? ParticleTypes.BUBBLE : ParticleTypes.ELECTRIC_SPARK,
                x, y, z, 0, 0.04, 0);
    }

    public static boolean isCausticRecipe(AbstractIndustrialRecipe recipe) {
        Fluid caustic = ModFluids.CAUSTIC_SOLUTION.getSource();
        FluidStack marker = new FluidStack(caustic, 1);
        for (SizedFluidIngredient req : recipe.getFluidIngredients()) {
            if (req.ingredient().test(marker))
                return true;
        }
        return false;
    }

    @Override
    protected List<ItemStack> getEffectiveItemResults(AbstractIndustrialRecipe recipe) {
        return configuredItemResults(recipe);
    }

    @Override
    protected List<Float> getEffectiveItemChances(AbstractIndustrialRecipe recipe) {
        return configuredItemChances(recipe);
    }

    @Override
    protected List<FluidStack> getEffectiveFluidResults(AbstractIndustrialRecipe recipe) {
        return configuredFluidResults(recipe);
    }

    public static List<ItemStack> configuredItemResults(AbstractIndustrialRecipe recipe) {
        return recipe.getItemResults();
    }

    public static List<Float> configuredItemChances(AbstractIndustrialRecipe recipe) {
        boolean enriched = isCausticRecipe(recipe);
        List<ItemStack> results = recipe.getItemResults();
        List<Float> baseChances = recipe.getItemChances();
        List<Float> adjusted = new ArrayList<>(results.size());
        for (int i = 0; i < results.size(); i++) {
            float chance = i < baseChances.size() ? baseChances.get(i) : 1.0f;
            if (enriched && chance < 1.0f) {
                ItemStack result = results.get(i);
                if (result.is(Items.IRON_INGOT))
                    chance = ModConfig.clampChance(ModConfig.ELECTROREFINING_IRON_BONUS_CHANCE.get());
                else if (result.is(Items.COPPER_INGOT))
                    chance = ModConfig.clampChance(ModConfig.ELECTROREFINING_COPPER_BONUS_CHANCE.get());
            }
            adjusted.add(chance);
        }
        return adjusted;
    }

    public static List<FluidStack> configuredFluidResults(AbstractIndustrialRecipe recipe) {
        boolean enriched = isCausticRecipe(recipe);
        Fluid sulfate = ModFluids.COPPER_SULFATE_SOLUTION.getSource();
        FluidStack marker = new FluidStack(sulfate, 1);
        List<FluidStack> scaled = new ArrayList<>();
        for (FluidStack result : recipe.getFluidResults()) {
            FluidStack copy = result.copy();
            if (enriched && FluidStack.isSameFluid(result, marker)) {
                copy.setAmount(ModConfig.clampCopperSulfateAmount(
                        ModConfig.ELECTROREFINING_COPPER_SULFATE_AMOUNT.get()));
            }
            scaled.add(copy);
        }
        return scaled;
    }
}
