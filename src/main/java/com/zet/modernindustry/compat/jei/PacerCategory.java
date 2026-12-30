package com.zet.modernindustry.compat.jei;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.PacerBlocks;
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
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** Material ledger for an unbacked minimum-size chamber and a single exchanger. */
public final class PacerCategory implements IRecipeCategory<PacerCategory.Entry> {
    public record Entry(String id, ItemStack charge, int salt, int gas) {}
    public static final RecipeType<Entry> TYPE = RecipeType.create(ModernIndustry.MODID, "pacer", Entry.class);
    private final IDrawable icon;

    public PacerCategory(IGuiHelper gui) {
        icon = gui.createDrawableItemLike(PacerBlocks.PACER_CONSOLE.get());
    }

    static List<Entry> entries(net.minecraft.world.item.crafting.RecipeManager recipes) {
        var entries = new ArrayList<Entry>();
        int heat = (int) Math.round(ModConfig.pacerCavityHeatPerStandardCharge() * ModConfig.pacerNaturalDomeBonusMultiplier());
        if (recipes.byKey(ModernIndustry.asResource("sequenced_assembly/standard_pulse_charge")).isPresent())
            entries.add(new Entry("standard", ModItems.STANDARD_PULSE_CHARGE.asStack(), heat, 250));
        if (recipes.byKey(ModernIndustry.asResource("sequenced_assembly/high_yield_fusion_capsule")).isPresent())
            entries.add(new Entry("high", ModItems.HIGH_YIELD_FUSION_CAPSULE.asStack(),
                    (int) Math.round(heat * ModConfig.pacerHighYieldPulseMultiplier()), 500));
        if (recipes.byKey(ModernIndustry.asResource("sequenced_assembly/catalytic_fusion_capsule")).isPresent())
            entries.add(new Entry("catalytic", ModItems.CATALYTIC_FUSION_CAPSULE.asStack(),
                    (int) Math.round(heat * ModConfig.pacerHighYieldPulseMultiplier() * 1.5), 250));
        entries.add(new Entry("exchange", ItemStack.EMPTY, 100, 0));
        return entries;
    }

    @Override public RecipeType<Entry> getRecipeType() { return TYPE; }
    @Override public Component getTitle() { return Component.translatable("modernindustry.jei.pacer"); }
    @Override public int getWidth() { return 176; }
    @Override public int getHeight() { return 76; }
    @Override public IDrawable getIcon() { return icon; }
    @Override public ResourceLocation getRegistryName(Entry e) { return ModernIndustry.asResource("pacer/" + e.id()); }

    private static void fluid(IRecipeLayoutBuilder b, RecipeIngredientRole role, int x, Fluid fluid, int mb) {
        b.addSlot(role, x, 25).setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1)
                .setFluidRenderer(mb, false, 16, 16).addFluidStack(fluid, mb);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder b, Entry e, IFocusGroup focus) {
        boolean exchange = e.charge().isEmpty();
        Fluid hot = ModFluids.SUPERHEATED_MOLTEN_SALT.getSource();
        Fluid cold = ModFluids.MOLTEN_SALT.getSource();
        fluid(b, RecipeIngredientRole.INPUT, 17, exchange ? hot : cold, e.salt());
        if (exchange) fluid(b, RecipeIngredientRole.INPUT, 47, Fluids.WATER, 20);
        else b.addInputSlot(47, 25).setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1)
                .addItemStack(e.charge());
        fluid(b, RecipeIngredientRole.OUTPUT, 113, exchange ? cold : hot, e.salt());
        fluid(b, RecipeIngredientRole.OUTPUT, 143, exchange ? ModFluids.SUPERCRITICAL_STEAM.getSource()
                : ModFluids.VENT_GAS.getSource(), exchange ? 20 : e.gas());
    }

    @Override
    public void draw(Entry e, IRecipeSlotsView slots, GuiGraphics graphics, double x, double y) {
        AllGuiTextures.JEI_ARROW.render(graphics, 76, 29);
        var font = Minecraft.getInstance().font;
        var title = Component.translatable("modernindustry.jei.pacer." + e.id());
        var info = Component.translatable("modernindustry.jei.pacer." + (e.gas() == 0 ? "ratio" : "yield"),
                e.salt(), e.gas());
        graphics.drawString(font, title, (176 - font.width(title)) / 2, 6, 0x20665e, false);
        graphics.drawString(font, info, (176 - font.width(info)) / 2, 51, 0x43403d, false);
        if (e.gas() != 0) {
            var note = Component.translatable("modernindustry.jei.pacer.scrub");
            graphics.drawString(font, note, (176 - font.width(note)) / 2, 64, 0x68552f, false);
        }
    }
}
