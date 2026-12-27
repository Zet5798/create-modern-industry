package com.zet.modernindustry.compat.jei;

import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.client.render.ModPartialModels;
import com.zet.modernindustry.machine.hydraulicpress.HydraulicPressRecipe;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModRecipeTypes;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.network.chat.Component;

public class HydraulicPressCategory extends AbstractIndustrialCategory<HydraulicPressRecipe> {

    public HydraulicPressCategory(IGuiHelper guiHelper) {
        super(guiHelper,
                ModRecipeTypes.HYDRAULIC_PRESS.getId(),
                Component.translatable("modernindustry.jei.hydraulic_press"),
                ModBlocks.HYDRAULIC_PRESS.get(),
                new AnimatedMachineDrawable(ModBlocks.HYDRAULIC_PRESS.get(),
                        ModPartialModels.HYDRAULIC_PRESS_HEAD, null,
                        AnimatedMachineDrawable.AnimationStyle.PRESS),
                ModConfig.HYDRAULIC_PRESS_STRESS_IMPACT.get(),
                DEFAULT_WIDTH,
                DEFAULT_HEIGHT);
    }

    @Override
    protected void setRecipe(IRecipeLayoutBuilder builder, HydraulicPressRecipe recipe, IFocusGroup focuses) {
        addStandardInputsAndOutputs(builder,
                recipe.getItemIngredients(),
                recipe.getFluidIngredients(),
                recipe.getItemResults(),
                recipe.getItemChances(),
                recipe.getFluidResults(),
                recipe.getFluidChances());
    }
}
