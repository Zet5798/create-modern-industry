package com.zet.modernindustry.compat.jei;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.ReactionVatBlockEntity;
import com.zet.modernindustry.power.VatCoolingRecipe;
import com.zet.modernindustry.registry.ModBlocks;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Data-driven JEI category listing every {@code modernindustry:vat_cooling}
 * recipe (including custom modpack pool conversions) alongside Air / Snow /
 * Blue Ice fan cooling rates.
 */
public class VatCoolingCategory implements IRecipeCategory<VatCoolingCategory.Entry> {

    public record Entry(ResourceLocation id, FluidStack input, FluidStack output,
            String tierKey, ItemStack coolant, double multiplier) {
    }

    public static final RecipeType<Entry> TYPE =
            RecipeType.create(ModernIndustry.MODID, "vat_cooling", Entry.class);

    public static List<Entry> entries(List<RecipeHolder<VatCoolingRecipe>> recipes) {
        List<Entry> out = new ArrayList<>();
        if (recipes == null || recipes.isEmpty()) {
            FluidStack in = ReactionVatBlockEntity.volatileStack(1000);
            FluidStack synth = ReactionVatBlockEntity.syntheticStack(1000);
            out.add(new Entry(ModernIndustry.asResource("vat_cooling/air"), in, synth, "air", ItemStack.EMPTY, 1.0));
            out.add(new Entry(ModernIndustry.asResource("vat_cooling/snow"), in, synth, "chilled",
                    new ItemStack(Blocks.SNOW_BLOCK), 2.0));
            out.add(new Entry(ModernIndustry.asResource("vat_cooling/blue_ice"), in, synth, "frost",
                    new ItemStack(Blocks.BLUE_ICE), 3.0));
            return out;
        }
        for (RecipeHolder<VatCoolingRecipe> holder : recipes) {
            if (!ModConfig.isRecipeEnabled(holder.id()))
                continue;
            VatCoolingRecipe recipe = holder.value();
            if (recipe.getFluidIngredients().isEmpty() || recipe.getFluidResults().isEmpty())
                continue;
            FluidStack[] matches = recipe.getFluidIngredients().get(0).getFluids();
            if (matches.length == 0)
                continue;
            int inAmt = Math.max(1, recipe.getFluidIngredients().get(0).amount());
            int scale = Math.max(1, 1000 / inAmt);
            FluidStack displayIn = matches[0].copyWithAmount(inAmt * scale);
            FluidStack displayOut = recipe.getFluidResults().get(0)
                    .copyWithAmount(recipe.getFluidResults().get(0).getAmount() * scale);
            double factor = recipe.getRateFactor();
            String min = recipe.getMinCoolingTier();
            if ("none".equals(min) || "air".equals(min)) {
                out.add(new Entry(ModernIndustry.asResource(holder.id().getPath() + "/air"),
                        displayIn, displayOut, "air", ItemStack.EMPTY, factor * 1.0));
            }
            if (!"frost".equals(min)) {
                out.add(new Entry(ModernIndustry.asResource(holder.id().getPath() + "/chilled"),
                        displayIn, displayOut, "chilled", new ItemStack(Blocks.SNOW_BLOCK), factor * 2.0));
            }
            out.add(new Entry(ModernIndustry.asResource(holder.id().getPath() + "/frost"),
                    displayIn, displayOut, "frost", new ItemStack(Blocks.BLUE_ICE), factor * 3.0));
        }
        return out;
    }

    private final IDrawable background;
    private final IDrawable icon;

    public VatCoolingCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(176, 72);
        this.icon = guiHelper.createDrawableItemLike(ModBlocks.REACTION_VAT.get());
    }

    @Override
    public RecipeType<Entry> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("modernindustry.jei.vat_cooling");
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
    public ResourceLocation getRegistryName(Entry recipe) {
        return recipe.id();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Entry recipe, IFocusGroup focuses) {
        builder.addInputSlot(14, 22)
                .setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1)
                .setFluidRenderer(Math.max(1000, recipe.input().getAmount()), false, 16, 16)
                .addFluidStack(recipe.input().getFluid(), recipe.input().getAmount());

        builder.addSlot(RecipeIngredientRole.CATALYST, 58, 22)
                .setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1)
                .addItemStack(new ItemStack(AllBlocks.ENCASED_FAN.get()));

        if (!recipe.coolant().isEmpty()) {
            builder.addSlot(RecipeIngredientRole.CATALYST, 80, 22)
                    .setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1)
                    .addItemStack(recipe.coolant());
        }

        builder.addOutputSlot(144, 22)
                .setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1)
                .setFluidRenderer(Math.max(1000, recipe.output().getAmount()), false, 16, 16)
                .addFluidStack(recipe.output().getFluid(), recipe.output().getAmount());
    }

    @Override
    public void draw(Entry recipe, IRecipeSlotsView slots, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        AllGuiTextures.JEI_ARROW.render(guiGraphics, 34, 26);
        AllGuiTextures.JEI_ARROW.render(guiGraphics, 108, 26);

        var font = Minecraft.getInstance().font;
        double rate = ModConfig.clampCondenseRate(ModConfig.REACTION_VAT_BASE_CONDENSE_RATE.get())
                * recipe.multiplier();
        Component tier = Component.translatable("modernindustry.tooltip.power.cooling." + recipe.tierKey());
        guiGraphics.drawString(font, tier, 14, 6, 0x2a7a6a, false);
        guiGraphics.drawString(font,
                Component.translatable("modernindustry.jei.vat_cooling_rate", String.format("%.0f", rate)),
                14, 54, 0x555555, false);
    }
}
