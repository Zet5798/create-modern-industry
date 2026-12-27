package com.zet.modernindustry.compat.jei;

import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.machine.precisionassembler.AssemblerMotion;
import com.zet.modernindustry.machine.precisionassembler.PrecisionAssemblerRecipe;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModRecipeTypes;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class PrecisionAssemblerCategory extends AbstractIndustrialCategory<PrecisionAssemblerRecipe>
        implements AssemblerMotion.Workpiece {
    private final ItemStack[] parts = new ItemStack[AssemblerMotion.MAX_PARTS];
    private ItemStack result = ItemStack.EMPTY;

    public PrecisionAssemblerCategory(IGuiHelper guiHelper) {
        super(guiHelper,
                ModRecipeTypes.PRECISION_ASSEMBLER.getId(),
                Component.translatable("modernindustry.jei.precision_assembler"),
                ModBlocks.PRECISION_ASSEMBLER.get(),
                new AnimatedMachineDrawable(ModBlocks.PRECISION_ASSEMBLER.get(), null, null,
                        AnimatedMachineDrawable.AnimationStyle.ASSEMBLER),
                ModConfig.PRECISION_ASSEMBLER_STRESS_IMPACT.get(),
                DEFAULT_WIDTH,
                104);
        machinePreview.setWorkpiece(this);
    }

    @Override
    public ItemStack getAssemblyPart(int index) {
        return index >= 0 && index < parts.length && parts[index] != null ? parts[index] : ItemStack.EMPTY;
    }

    @Override
    public ItemStack getActiveDisplayOutput() {
        return result;
    }

    @Override
    protected void draw(PrecisionAssemblerRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics,
            double mouseX, double mouseY) {
        int count = 0;
        result = ItemStack.EMPTY;
        var views = slots.getSlotViews();
        for (int i = 0; i < views.size(); i++) {
            var slot = views.get(i);
            ItemStack stack = slot.getDisplayedItemStack().orElse(ItemStack.EMPTY);
            if (stack.isEmpty())
                continue;
            if (slot.getRole() == RecipeIngredientRole.INPUT && count < parts.length)
                parts[count++] = stack;
            else if (slot.getRole() == RecipeIngredientRole.OUTPUT && result.isEmpty())
                result = stack;
        }
        while (count < parts.length)
            parts[count++] = ItemStack.EMPTY;
        super.draw(recipe, slots, graphics, mouseX, mouseY);
    }

    @Override
    protected void setRecipe(IRecipeLayoutBuilder builder, PrecisionAssemblerRecipe recipe, IFocusGroup focuses) {
        addStandardInputsAndOutputs(builder,
                recipe.getItemIngredients(),
                recipe.getFluidIngredients(),
                recipe.getItemResults(),
                recipe.getItemChances(),
                recipe.getFluidResults(),
                recipe.getFluidChances());
    }
}
