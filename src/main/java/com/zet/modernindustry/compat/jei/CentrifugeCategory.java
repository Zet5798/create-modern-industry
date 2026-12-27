package com.zet.modernindustry.compat.jei;

import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.client.render.ModPartialModels;
import com.zet.modernindustry.machine.centrifuge.CentrifugeRecipe;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModRecipeTypes;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.network.chat.Component;

public class CentrifugeCategory extends AbstractIndustrialCategory<CentrifugeRecipe> {

    public CentrifugeCategory(IGuiHelper guiHelper) {
        super(guiHelper,
                ModRecipeTypes.CENTRIFUGE.getId(),
                Component.translatable("modernindustry.jei.centrifuge"),
                ModBlocks.CENTRIFUGE.get(),
                new AnimatedMachineDrawable(ModBlocks.CENTRIFUGE.get(),
                        ModPartialModels.CENTRIFUGE_DRUM, null,
                        AnimatedMachineDrawable.AnimationStyle.CENTRIFUGE),
                ModConfig.CENTRIFUGE_STRESS_IMPACT.get(),
                DEFAULT_WIDTH,
                DEFAULT_HEIGHT);
    }

    @Override
    protected void setRecipe(IRecipeLayoutBuilder builder, CentrifugeRecipe recipe, IFocusGroup focuses) {
        addStandardInputsAndOutputs(builder,
                recipe.getItemIngredients(),
                recipe.getFluidIngredients(),
                recipe.getItemResults(),
                recipe.getItemChances(),
                recipe.getFluidResults(),
                recipe.getFluidChances());
    }
}
