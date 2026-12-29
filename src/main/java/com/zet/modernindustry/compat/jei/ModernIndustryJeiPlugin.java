package com.zet.modernindustry.compat.jei;

import com.zet.modernindustry.registry.PacerBlocks;
import java.util.List;

import com.simibubi.create.AllBlocks;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.machine.centrifuge.CentrifugeRecipe;
import com.zet.modernindustry.machine.recipe.AbstractIndustrialRecipe;
import com.zet.modernindustry.machine.electrolyzer.ElectrolyzerRecipe;
import com.zet.modernindustry.machine.electrorefining.ElectrorefiningRecipe;
import com.zet.modernindustry.machine.hydraulicpress.HydraulicPressRecipe;
import com.zet.modernindustry.machine.precisionassembler.PrecisionAssemblerRecipe;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModRecipeTypes;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

/**
 * JEI entry point: registers machine categories, recipes and catalysts.
 */
@JeiPlugin
public class ModernIndustryJeiPlugin implements IModPlugin {

    public static final RecipeType<RecipeHolder<HydraulicPressRecipe>> HYDRAULIC_PRESS =
            RecipeType.createRecipeHolderType(ModRecipeTypes.HYDRAULIC_PRESS.getId());

    public static final RecipeType<RecipeHolder<ElectrolyzerRecipe>> ELECTROLYZER =
            RecipeType.createRecipeHolderType(ModRecipeTypes.ELECTROLYZER.getId());

    public static final RecipeType<RecipeHolder<ElectrorefiningRecipe>> ELECTROREFINING =
            RecipeType.createRecipeHolderType(ModRecipeTypes.ELECTROREFINING.getId());

    public static final RecipeType<RecipeHolder<CentrifugeRecipe>> CENTRIFUGE =
            RecipeType.createRecipeHolderType(ModRecipeTypes.CENTRIFUGE.getId());

    public static final RecipeType<RecipeHolder<PrecisionAssemblerRecipe>> PRECISION_ASSEMBLER =
            RecipeType.createRecipeHolderType(ModRecipeTypes.PRECISION_ASSEMBLER.getId());

    @Override
    public ResourceLocation getPluginUid() {
        return ModernIndustry.asResource("jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new HydraulicPressCategory(guiHelper),
                new ElectrolyzerCategory(guiHelper),
                new ElectrorefiningCategory(guiHelper),
                new CentrifugeCategory(guiHelper),
                new PrecisionAssemblerCategory(guiHelper),
                new VatCoolingCategory(guiHelper),
                new PacerCategory(guiHelper),
                new GeneratorFuelsCategory(guiHelper));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        Level level = Minecraft.getInstance().level;
        if (level == null)
            return;
        net.minecraft.world.item.crafting.RecipeType<HydraulicPressRecipe> pressType =
                ModRecipeTypes.HYDRAULIC_PRESS.getTypeAs();
        List<RecipeHolder<HydraulicPressRecipe>> pressRecipes = enabled(level.getRecipeManager()
                .getAllRecipesFor(pressType));
        registration.addRecipes(HYDRAULIC_PRESS, pressRecipes);

        net.minecraft.world.item.crafting.RecipeType<ElectrolyzerRecipe> electrolyzerType =
                ModRecipeTypes.ELECTROLYZER.getTypeAs();
        List<RecipeHolder<ElectrolyzerRecipe>> electrolyzerRecipes = enabled(level.getRecipeManager()
                .getAllRecipesFor(electrolyzerType));
        registration.addRecipes(ELECTROLYZER, electrolyzerRecipes);

        net.minecraft.world.item.crafting.RecipeType<ElectrorefiningRecipe> electrorefiningType =
                ModRecipeTypes.ELECTROREFINING.getTypeAs();
        List<RecipeHolder<ElectrorefiningRecipe>> electrorefiningRecipes = enabled(level.getRecipeManager()
                .getAllRecipesFor(electrorefiningType));
        registration.addRecipes(ELECTROREFINING, electrorefiningRecipes);

        net.minecraft.world.item.crafting.RecipeType<CentrifugeRecipe> centrifugeType =
                ModRecipeTypes.CENTRIFUGE.getTypeAs();
        List<RecipeHolder<CentrifugeRecipe>> centrifugeRecipes = enabled(level.getRecipeManager()
                .getAllRecipesFor(centrifugeType));
        registration.addRecipes(CENTRIFUGE, centrifugeRecipes);

        net.minecraft.world.item.crafting.RecipeType<PrecisionAssemblerRecipe> assemblerType =
                ModRecipeTypes.PRECISION_ASSEMBLER.getTypeAs();
        List<RecipeHolder<PrecisionAssemblerRecipe>> assemblerRecipes = enabled(level.getRecipeManager()
                .getAllRecipesFor(assemblerType));
        registration.addRecipes(PRECISION_ASSEMBLER, assemblerRecipes);

        var coolingType = ModRecipeTypes.VAT_COOLING
                .<com.zet.modernindustry.power.VatCoolingRecipe>getTypeAs();
        var customCooling = level.getRecipeManager().getAllRecipesFor(coolingType);
        if (!customCooling.isEmpty())
            registration.addRecipes(VatCoolingCategory.TYPE, VatCoolingCategory.entries(customCooling));
        registration.addRecipes(PacerCategory.TYPE, PacerCategory.entries(level.getRecipeManager()));
        registration.addRecipes(GeneratorFuelsCategory.TYPE, GeneratorFuelsCategory.entries());
    }

    private static <T extends AbstractIndustrialRecipe> List<RecipeHolder<T>> enabled(
            List<RecipeHolder<T>> recipes) {
        return recipes.stream().filter(holder -> ModConfig.isRecipeEnabled(holder.id())).toList();
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalysts(HYDRAULIC_PRESS, ModBlocks.HYDRAULIC_PRESS.get());
        registration.addRecipeCatalysts(ELECTROLYZER, ModBlocks.ELECTROLYZER.get());
        registration.addRecipeCatalysts(ELECTROREFINING, ModBlocks.ELECTROREFINING_CELL.get());
        registration.addRecipeCatalysts(CENTRIFUGE, ModBlocks.CENTRIFUGE.get());
        registration.addRecipeCatalysts(PRECISION_ASSEMBLER, ModBlocks.PRECISION_ASSEMBLER.get());
        registration.addRecipeCatalysts(VatCoolingCategory.TYPE,
                ModBlocks.REACTION_VAT.get(), AllBlocks.ENCASED_FAN.get());
        registration.addRecipeCatalysts(PacerCategory.TYPE, PacerBlocks.PACER_CONSOLE.get(),
                PacerBlocks.WELLHEAD_FLANGE.get(), PacerBlocks.BOREHOLE_CASING.get(),
                PacerBlocks.PRESSURE_RELIEF_VALVE.get(), PacerBlocks.CAVITY_DISSOLVER.get(),
                PacerBlocks.DROP_BREECH.get(), PacerBlocks.GAS_SCRUBBER.get(),
                PacerBlocks.HEAT_EXCHANGER.get(), PacerBlocks.MEGA_TURBINE.get());
        registration.addRecipeCatalysts(GeneratorFuelsCategory.TYPE,
                ModBlocks.INDUSTRIAL_TURBINE.get(), ModBlocks.REACTION_VAT.get(), ModBlocks.FUEL_ENGINE.get(),
                ModBlocks.ENGINE_CYLINDER.get());
    }
}
