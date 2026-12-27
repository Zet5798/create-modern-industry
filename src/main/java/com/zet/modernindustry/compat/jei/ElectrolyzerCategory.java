package com.zet.modernindustry.compat.jei;

import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.client.render.ModPartialModels;
import com.zet.modernindustry.machine.electrolyzer.ElectrolyzerRecipe;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModRecipeTypes;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.network.chat.Component;

public class ElectrolyzerCategory extends AbstractIndustrialCategory<ElectrolyzerRecipe> {

    public ElectrolyzerCategory(IGuiHelper guiHelper) {
        super(guiHelper,
                ModRecipeTypes.ELECTROLYZER.getId(),
                Component.translatable("modernindustry.jei.electrolyzer"),
                ModBlocks.ELECTROLYZER.get(),
                new AnimatedMachineDrawable(ModBlocks.ELECTROLYZER.get(),
                        ModPartialModels.ELECTROLYZER_BUBBLES,
                        ModPartialModels.ELECTROLYZER_ELECTRODES,
                        AnimatedMachineDrawable.AnimationStyle.ELECTROLYZER),
                ModConfig.ELECTROLYZER_STRESS_IMPACT.get(),
                DEFAULT_WIDTH,
                88);
    }

    @Override
    protected void setRecipe(IRecipeLayoutBuilder builder, ElectrolyzerRecipe recipe, IFocusGroup focuses) {
        addStandardInputsAndOutputs(builder,
                recipe.getItemIngredients(),
                recipe.getFluidIngredients(),
                recipe.getItemResults(),
                recipe.getFluidResults());
    }
}
