package com.zet.modernindustry.compat.jei;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModTags;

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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/**
 * Dedicated JEI category showing every fluid accepted by the
 * {@code Industrial Turbine} ({@code #modernindustry:turbine_fuels}) and
 * {@code Fuel Engine} ({@code #modernindustry:engine_fuels}), including custom
 * modpack fuels.
 */
public class GeneratorFuelsCategory implements IRecipeCategory<GeneratorFuelsCategory.Entry> {

    public record Entry(ResourceLocation id, Fluid fluid, boolean turbine, int su, int rpm, String burnText) {
    }

    public static final RecipeType<Entry> TYPE =
            RecipeType.create(ModernIndustry.MODID, "generator_fuels", Entry.class);

    public static List<Entry> entries() {
        List<Entry> out = new ArrayList<>();
        Set<Fluid> turbineFluids = new LinkedHashSet<>();
        Set<Fluid> engineFluids = new LinkedHashSet<>();

        for (Fluid f : BuiltInRegistries.FLUID) {
            if (!f.defaultFluidState().isSource() || ModFluids.VENT_GAS.is(f))
                continue;
            if (f != ModFluids.SPENT_STEAM.getSource() && f.defaultFluidState().is(ModTags.TURBINE_FUELS))
                turbineFluids.add(f);
            if (f.defaultFluidState().is(ModTags.ENGINE_FUELS))
                engineFluids.add(f);
        }

        int baseVatSu = (int) Math.round(ModConfig.effectiveTurbineBaseSu());
        for (Fluid f : turbineFluids) {
            ResourceLocation key = BuiltInRegistries.FLUID.getKey(f);
            out.add(new Entry(
                    ModernIndustry.asResource("generator_fuels/turbine_" + key.getNamespace() + "_" + key.getPath()),
                    f, true, baseVatSu * 2, 32,
                    String.format("%d–%d SU · Boiler/Pipe", baseVatSu, (int) Math.round(baseVatSu * 4 * 1.25))));
        }

        int synSu = (int) Math.round(ModConfig.effectiveFuelEngineSyntheticSu());
        int synRpm = ModConfig.effectiveFuelEngineSyntheticRpm();
        int synInterval = ModConfig.clampTicks(ModConfig.FUEL_ENGINE_SYNTHETIC_BURN_INTERVAL.get(), 1200);
        int synSecPerBucket = Math.max(1, (1000 * synInterval) / 20);

        int h2Su = (int) Math.round(ModConfig.effectiveFuelEngineHydrogenSu());
        int h2Rpm = ModConfig.effectiveFuelEngineHydrogenRpm();
        int h2Drain = ModConfig.engineHydrogenDrain();

        for (Fluid f : engineFluids) {
            ResourceLocation key = BuiltInRegistries.FLUID.getKey(f);
            boolean isGas = f.defaultFluidState().is(ModTags.GASES);
            out.add(new Entry(
                    ModernIndustry.asResource("generator_fuels/engine_" + key.getNamespace() + "_" + key.getPath()),
                    f, false, isGas ? h2Su : synSu, isGas ? h2Rpm : synRpm,
                    isGas
                            ? String.format("%d SU @ %d RPM · %d mB/t", h2Su, h2Rpm, h2Drain)
                            : String.format("%d SU @ %d RPM · %ds/B", synSu, synRpm, synSecPerBucket)));
        }
        return out;
    }

    private final IDrawable background;
    private final IDrawable icon;

    public GeneratorFuelsCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(176, 78);
        this.icon = guiHelper.createDrawableItemLike(ModBlocks.INDUSTRIAL_TURBINE.get());
    }

    @Override
    public RecipeType<Entry> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("modernindustry.jei.generator_fuels");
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
        builder.addInputSlot(54, 22)
                .setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1)
                .setFluidRenderer(1000, false, 16, 16)
                .addFluidStack(recipe.fluid(), 1000);

        builder.addSlot(RecipeIngredientRole.CATALYST, 104, 22)
                .setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1)
                .addItemStack(new ItemStack(recipe.turbine()
                        ? ModBlocks.INDUSTRIAL_TURBINE.get()
                        : ModBlocks.FUEL_ENGINE.get()));
    }

    @Override
    public void draw(Entry recipe, IRecipeSlotsView slots, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        AllGuiTextures.JEI_ARROW.render(guiGraphics, 76, 26);
        var font = Minecraft.getInstance().font;
        Component header = Component.translatable(recipe.turbine()
                ? "modernindustry.jei.generator_fuels.turbine"
                : "modernindustry.jei.generator_fuels.engine");
        guiGraphics.drawString(font, header, (176 - font.width(header)) / 2, 6, recipe.turbine() ? 0x2a7a6a : 0x7a5c28, false);
        String stats = recipe.burnText();
        guiGraphics.drawString(font, stats, (176 - font.width(stats)) / 2, 45, 0x404040, false);
        String note = recipe.turbine() ? "turbine_note"
                : recipe.fluid().defaultFluidState().is(ModTags.GASES) ? "gas_note" : "engine_note";
        Component hint = Component.translatable("modernindustry.jei.generator_fuels." + note);
        guiGraphics.drawString(font, hint, (176 - font.width(hint)) / 2, 60, 0x666666, false);
    }
}
