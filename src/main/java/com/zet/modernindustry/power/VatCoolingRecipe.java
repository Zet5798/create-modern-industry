package com.zet.modernindustry.power;

import java.util.List;

import com.zet.modernindustry.machine.recipe.AbstractIndustrialRecipe;
import com.zet.modernindustry.registry.ModRecipeTypes;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/**
 * Data-driven fan-cooled Reaction Vat conversion recipe
 * ({@code modernindustry:vat_cooling}).
 *
 * <p>Uses {@link AbstractIndustrialRecipe} / {@link ModRecipeTypes#VAT_COOLING}
 * so modpacks can add custom open-pool cooling conversions (e.g. Steam -> Water,
 * molten fluids -> cooled fuels) purely via JSON.</p>
 */
public class VatCoolingRecipe extends AbstractIndustrialRecipe {

    public VatCoolingRecipe(ModRecipeTypes type,
            List<Ingredient> ingredients,
            List<SizedFluidIngredient> fluidIngredients,
            List<ItemStack> results,
            List<FluidStack> fluidResults,
            int processingTime) {
        super(type, ingredients, fluidIngredients, results, fluidResults, processingTime);
    }

    /**
     * Conversion multiplier relative to {@code reaction_vat.baseCondenseRate}:
     * {@code processing_time = 100} means 1.0x baseline speed.
     */
    public double getRateFactor() {
        return 100.0 / Math.max(1, getProcessingTime());
    }
}
