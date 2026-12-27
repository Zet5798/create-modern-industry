package com.zet.modernindustry.machine.electrorefining;

import java.util.List;

import com.zet.modernindustry.machine.recipe.AbstractIndustrialRecipe;
import com.zet.modernindustry.registry.ModRecipeTypes;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/**
 * Recipe for the {@link ElectrorefiningCellBlockEntity}: crushed raw ore +
 * water in, refined ingot (+ byproduct fluid) out.
 */
public class ElectrorefiningRecipe extends AbstractIndustrialRecipe {

    public ElectrorefiningRecipe(ModRecipeTypes type,
            List<Ingredient> ingredients,
            List<SizedFluidIngredient> fluidIngredients,
            List<ItemStack> results,
            List<FluidStack> fluidResults,
            int processingTime) {
        super(type, ingredients, fluidIngredients, results, fluidResults, processingTime);
    }
}
