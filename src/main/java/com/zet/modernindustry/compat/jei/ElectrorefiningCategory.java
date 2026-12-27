package com.zet.modernindustry.compat.jei;

import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.client.render.ModPartialModels;
import com.zet.modernindustry.machine.electrorefining.ElectrorefiningCellBlockEntity;
import com.zet.modernindustry.machine.electrorefining.ElectrorefiningRecipe;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModRecipeTypes;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.network.chat.Component;

public class ElectrorefiningCategory extends AbstractIndustrialCategory<ElectrorefiningRecipe> {

    public ElectrorefiningCategory(IGuiHelper guiHelper) {
        super(guiHelper,
                ModRecipeTypes.ELECTROREFINING.getId(),
                Component.translatable("modernindustry.jei.electrorefining"),
                ModBlocks.ELECTROREFINING_CELL.get(),
                new AnimatedMachineDrawable(ModBlocks.ELECTROREFINING_CELL.get(),
                        ModPartialModels.ELECTROREFINING_CELL_ELECTRODES, null,
                        AnimatedMachineDrawable.AnimationStyle.ELECTROREFINING),
                ModConfig.ELECTROREFINING_STRESS_IMPACT.get(),
                DEFAULT_WIDTH,
                DEFAULT_HEIGHT);
    }

    @Override
    protected void setRecipe(IRecipeLayoutBuilder builder, ElectrorefiningRecipe recipe, IFocusGroup focuses) {
        addStandardInputsAndOutputs(builder,
                recipe.getItemIngredients(),
                recipe.getFluidIngredients(),
                ElectrorefiningCellBlockEntity.configuredItemResults(recipe),
                ElectrorefiningCellBlockEntity.configuredItemChances(recipe),
                ElectrorefiningCellBlockEntity.configuredFluidResults(recipe),
                recipe.getFluidChances());
    }
}
