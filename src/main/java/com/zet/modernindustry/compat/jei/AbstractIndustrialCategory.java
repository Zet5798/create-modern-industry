package com.zet.modernindustry.compat.jei;

import java.util.List;

import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.zet.modernindustry.machine.recipe.AbstractIndustrialRecipe;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/**
 * Create-styled JEI category base: uses Create slot frames, arrows, drop
 * shadow, a live 3D animated machine preview and RPM/SU metadata.
 */
public abstract class AbstractIndustrialCategory<T extends AbstractIndustrialRecipe>
        implements IRecipeCategory<RecipeHolder<T>> {

    public static final int DEFAULT_WIDTH = 176;
    public static final int DEFAULT_HEIGHT = 82;

    protected final IGuiHelper guiHelper;
    protected final RecipeType<RecipeHolder<T>> recipeType;
    protected final Component title;
    protected final IDrawable background;
    protected final IDrawable icon;
    protected final AnimatedMachineDrawable machinePreview;
    protected final double baseStressImpact;

    @SuppressWarnings("unchecked")
    protected AbstractIndustrialCategory(IGuiHelper guiHelper,
            ResourceLocation recipeId,
            Component title,
            ItemLike iconItem,
            AnimatedMachineDrawable machinePreview,
            double baseStressImpact,
            int width,
            int height) {
        this.guiHelper = guiHelper;
        this.recipeType = (RecipeType<RecipeHolder<T>>) (RecipeType<?>) RecipeType
                .createRecipeHolderType(recipeId);
        this.title = title;
        this.background = guiHelper.createBlankDrawable(width, height);
        this.icon = guiHelper.createDrawableItemLike(iconItem);
        this.machinePreview = machinePreview;
        this.baseStressImpact = baseStressImpact;
    }

    @Override
    public RecipeType<RecipeHolder<T>> getRecipeType() {
        return recipeType;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public ResourceLocation getRegistryName(RecipeHolder<T> recipe) {
        return recipe.id();
    }

    @Override
    public final void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<T> holder, IFocusGroup focuses) {
        setRecipe(builder, holder.value(), focuses);
    }

    protected void addStandardInputsAndOutputs(IRecipeLayoutBuilder builder,
            List<Ingredient> itemInputs,
            List<SizedFluidIngredient> fluidInputs,
            List<ItemStack> itemOutputs,
            List<FluidStack> fluidOutputs) {
        addStandardInputsAndOutputs(builder, itemInputs, fluidInputs, itemOutputs, List.of(), fluidOutputs, List.of());
    }

    protected void addStandardInputsAndOutputs(IRecipeLayoutBuilder builder,
            List<Ingredient> itemInputs,
            List<SizedFluidIngredient> fluidInputs,
            List<ItemStack> itemOutputs,
            List<Float> itemChances,
            List<FluidStack> fluidOutputs,
            List<Float> fluidChances) {
        int inputX = 12;
        int outputX = background.getWidth() - 28;
        int startY = 8;
        int row = 0;

        for (Ingredient ingredient : itemInputs) {
            builder.addInputSlot(inputX, startY + row * 20)
                    .setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1)
                    .addIngredients(ingredient);
            row++;
        }
        for (SizedFluidIngredient fluidIngredient : fluidInputs) {
            IRecipeSlotBuilder slot = builder.addInputSlot(inputX, startY + row * 20)
                    .setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1)
                    .setFluidRenderer(Math.max(fluidIngredient.amount(), 1000), false, 16, 16);
            for (FluidStack fluid : fluidIngredient.getFluids())
                slot.addFluidStack(fluid.getFluid(), fluidIngredient.amount());
            row++;
        }

        row = 0;
        for (int i = 0; i < itemOutputs.size(); i++) {
            ItemStack itemResult = itemOutputs.get(i);
            float chance = i < itemChances.size() ? itemChances.get(i) : 1.0f;
            IRecipeSlotBuilder slot = builder.addOutputSlot(outputX, startY + row * 20)
                    .setBackground(CreateRecipeCategory.getRenderedSlot(chance), -1, -1)
                    .addItemStack(itemResult);
            if (chance < 0.999f) {
                int pct = Math.round(chance * 100.0f);
                slot.addRichTooltipCallback((view, tooltip) -> tooltip.add(
                        Component.translatable("modernindustry.jei.chance", pct)));
            }
            row++;
        }
        for (int i = 0; i < fluidOutputs.size(); i++) {
            FluidStack fluidResult = fluidOutputs.get(i);
            float chance = i < fluidChances.size() ? fluidChances.get(i) : 1.0f;
            IRecipeSlotBuilder slot = builder.addOutputSlot(outputX, startY + row * 20)
                    .setBackground(CreateRecipeCategory.getRenderedSlot(chance), -1, -1)
                    .setFluidRenderer(Math.max(fluidResult.getAmount(), 1000), false, 16, 16)
                    .addFluidStack(fluidResult.getFluid(), fluidResult.getAmount());
            if (chance < 0.999f) {
                int pct = Math.round(chance * 100.0f);
                slot.addRichTooltipCallback((view, tooltip) -> tooltip.add(
                        Component.translatable("modernindustry.jei.chance", pct)));
            }
            row++;
        }
    }

    protected abstract void setRecipe(IRecipeLayoutBuilder builder, T recipe, IFocusGroup focuses);

    @Override
    public void draw(RecipeHolder<T> holder, IRecipeSlotsView slots, GuiGraphics guiGraphics,
            double mouseX, double mouseY) {
        draw(holder.value(), slots, guiGraphics, mouseX, mouseY);
    }

    protected void draw(T recipe, IRecipeSlotsView slots, GuiGraphics guiGraphics,
            double mouseX, double mouseY) {
        int midX = background.getWidth() / 2;
        int previewY = background.getHeight() / 2 - 14;
        AllGuiTextures.JEI_SHADOW.render(guiGraphics, midX - 26, previewY + 26);
        AllGuiTextures.JEI_ARROW.render(guiGraphics, 34, previewY + 8);
        AllGuiTextures.JEI_ARROW.render(guiGraphics, background.getWidth() - 62, previewY + 8);
        machinePreview.draw(guiGraphics, midX - 2, previewY + 14);

        var font = Minecraft.getInstance().font;
        if (recipe.getHeatRequirement() != AbstractIndustrialRecipe.HeatRequirement.NONE) {
            AllGuiTextures.JEI_HEAT_BAR.render(guiGraphics, midX - 28, previewY + 34);
            guiGraphics.drawString(font,
                    Component.translatable("modernindustry.jei.heat." + recipe.getHeatRequirement().serializedName),
                    midX - 24, previewY + 36, 0xFFFFFF, true);
        }
        guiGraphics.drawString(font,
                Component.translatable("modernindustry.jei.processing_time", recipe.getProcessingTime()),
                2, background.getHeight() - 10, 0x555555, false);
        Component suText = Component.translatable("modernindustry.jei.stress_impact",
                (int) Math.round(baseStressImpact));
        guiGraphics.drawString(font, suText,
                background.getWidth() - font.width(suText) - 2, background.getHeight() - 10, 0x7a5c28, false);
    }

    @Override
    public List<Component> getTooltipStrings(RecipeHolder<T> holder, IRecipeSlotsView slots,
            double mouseX, double mouseY) {
        return getTooltipStrings(holder.value(), slots, mouseX, mouseY);
    }

    protected List<Component> getTooltipStrings(T recipe, IRecipeSlotsView slots, double mouseX, double mouseY) {
        return List.of();
    }
}
