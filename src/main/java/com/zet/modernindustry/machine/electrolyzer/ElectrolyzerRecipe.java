package com.zet.modernindustry.machine.electrolyzer;

import java.util.List;

import com.zet.modernindustry.machine.recipe.AbstractIndustrialRecipe;
import com.zet.modernindustry.registry.ModRecipeTypes;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/**
 * Recipe for the {@link ElectrolyzerBlockEntity}: water (drained from the
 * electrode-face tank) plus optional item ingredients (salt) produce gas and
 * liquid outputs.
 */
public class ElectrolyzerRecipe extends AbstractIndustrialRecipe {

    public ElectrolyzerRecipe(ModRecipeTypes type,
            List<Ingredient> ingredients,
            List<SizedFluidIngredient> fluidIngredients,
            List<ItemStack> results,
            List<FluidStack> fluidResults,
            int processingTime) {
        super(type, ingredients, fluidIngredients, results, fluidResults, processingTime);
    }
}
