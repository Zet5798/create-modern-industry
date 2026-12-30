package com.zet.modernindustry.datagen;

import com.zet.modernindustry.power.pacer.PacerManual;
import com.zet.modernindustry.registry.PacerBlocks;
import java.util.concurrent.CompletableFuture;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.ModTags;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.world.item.Items;

/**
 * Single source of truth for crafting recipes: Create-tiered machines
 * (Andesite -> Copper -> Brass, no redstone_block placeholder) and the
 * industrial building set.
 */
public class ModRecipeProvider extends RecipeProvider {

    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput out, HolderLookup.Provider registries) {
        buildRecipes(out);
    }

    @Override
    protected void buildRecipes(RecipeOutput out) {
        buildPacerRecipes(out);
        buildMachineRecipes(out);
    }

    private void buildPacerRecipes(RecipeOutput out) {
        var plate = ModTags.PLATES_IRON;
        var liner = PacerBlocks.CAVITY_LINER.get();
        var pipe = AllBlocks.FLUID_PIPE.get();
        var component = ModItems.INDUSTRIAL_COMPONENT.get();
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, PacerBlocks.CAVITY_LINER.get(), 16)
                .pattern("PBP").pattern("BXB").pattern("PBP")
                .define('P', plate)
                .define('B', ModTags.PACER_CONCRETE_BACKING_ITEM)
                .define('X', AllItems.STURDY_SHEET.get())
                .unlockedBy("has_plate", has(plate))
                .save(out, ModernIndustry.asResource("cavity_liner"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, PacerBlocks.ARMORED_VIEWPORT.get(), 8)
                .pattern("BBB").pattern("BXB").pattern("BBB")
                .define('B', liner)
                .define('X', Items.GLASS)
                .unlockedBy("has_plate", has(plate))
                .save(out, ModernIndustry.asResource("armored_viewport"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, PacerBlocks.DROP_BREECH.get(), 1)
                .pattern("PBP").pattern("PXP").pattern("PBP")
                .define('P', liner)
                .define('B', AllBlocks.CHUTE.get())
                .define('X', AllItems.PRECISION_MECHANISM.get())
                .unlockedBy("has_plate", has(plate))
                .save(out, ModernIndustry.asResource("drop_breech"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, PacerBlocks.SPRAY_NOZZLE.get(), 2)
                .pattern("PBP").pattern(" X ")
                .define('P', AllItems.COPPER_SHEET.get())
                .define('B', pipe)
                .define('X', liner)
                .unlockedBy("has_plate", has(plate))
                .save(out, ModernIndustry.asResource("spray_nozzle"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, PacerBlocks.SUMP_DRAIN.get(), 1)
                .pattern("PPP").pattern("BXB").pattern(" B ")
                .define('P', liner)
                .define('B', AllItems.BRASS_SHEET.get())
                .define('X', pipe)
                .unlockedBy("has_plate", has(plate))
                .save(out, ModernIndustry.asResource("sump_drain"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, PacerBlocks.BLAST_VALVE.get(), 1)
                .pattern("PBP").pattern("BXB").pattern("PBP")
                .define('P', plate)
                .define('B', pipe)
                .define('X', AllItems.PRECISION_MECHANISM.get())
                .unlockedBy("has_plate", has(plate))
                .save(out, ModernIndustry.asResource("blast_valve"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, PacerBlocks.PACER_CONSOLE.get(), 1)
                .pattern("PBP").pattern("BXB").pattern("PPP")
                .define('P', AllBlocks.BRASS_CASING.get())
                .define('B', AllItems.ELECTRON_TUBE.get())
                .define('X', ModItems.INDUSTRY_CORE.get())
                .unlockedBy("has_plate", has(plate))
                .save(out, ModernIndustry.asResource("pacer_console"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, PacerBlocks.HEAT_EXCHANGER.get(), 1)
                .pattern("PBP").pattern("BXB").pattern("PBP")
                .define('P', AllItems.COPPER_SHEET.get())
                .define('B', pipe)
                .define('X', component)
                .unlockedBy("has_plate", has(plate))
                .save(out, ModernIndustry.asResource("heat_exchanger"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, PacerBlocks.GAS_SCRUBBER.get(), 1)
                .pattern("PBP").pattern("PXP").pattern("PBP")
                .define('P', plate)
                .define('B', AllItems.PROPELLER.get())
                .define('X', AllBlocks.COPPER_CASING.get())
                .unlockedBy("has_plate", has(plate))
                .save(out, ModernIndustry.asResource("gas_scrubber"));
        // Mega Steam Turbine, Casing, and Shaft are crafted exclusively in Create Mechanical Crafters
        // (see data/modernindustry/recipe/mechanical_crafting/*.json).
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, PacerManual.createStack())
                .requires(Items.BOOK)
                .requires(Items.REDSTONE)
                .requires(ModItems.SALT.get())
                .unlockedBy("has_pacer_console", has(PacerBlocks.PACER_CONSOLE.get()))
                .save(out, ModernIndustry.asResource("pacer_manual"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.SALT_DOME_PROBE.get(), 1)
                .pattern(" S ").pattern("PCP").pattern(" S ")
                .define('S', ModItems.SALT.get())
                .define('P', AllItems.COPPER_SHEET.get())
                .define('C', Items.COMPASS)
                .unlockedBy("has_salt", has(ModItems.SALT.get()))
                .save(out, ModernIndustry.asResource("salt_dome_probe"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, PacerBlocks.BOREHOLE_CASING.get(), 8)
                .pattern("PCP").pattern("P P").pattern("PCP")
                .define('P', plate)
                .define('C', pipe)
                .unlockedBy("has_plate", has(plate))
                .save(out, ModernIndustry.asResource("borehole_casing"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, PacerBlocks.WELLHEAD_FLANGE.get(), 1)
                .pattern("BGB").pattern("CXC").pattern("BGB")
                .define('B', AllItems.BRASS_SHEET.get())
                .define('G', ModItems.GEAR_BLANK.get())
                .define('C', pipe)
                .define('X', PacerBlocks.BOREHOLE_CASING.get())
                .unlockedBy("has_borehole", has(PacerBlocks.BOREHOLE_CASING.get()))
                .save(out, ModernIndustry.asResource("wellhead_flange"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, PacerBlocks.CAVITY_DISSOLVER.get(), 1)
                .pattern("PBP").pattern("DXD").pattern(" C ")
                .define('P', plate)
                .define('B', AllBlocks.BRASS_CASING.get())
                .define('D', AllBlocks.MECHANICAL_DRILL.get())
                .define('X', component)
                .define('C', pipe)
                .unlockedBy("has_borehole", has(PacerBlocks.BOREHOLE_CASING.get()))
                .save(out, ModernIndustry.asResource("cavity_dissolver"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, PacerBlocks.PRESSURE_RELIEF_VALVE.get(), 1)
                .pattern(" B ").pattern("PXP").pattern(" C ")
                .define('B', AllItems.BRASS_SHEET.get())
                .define('P', AllItems.COPPER_SHEET.get())
                .define('X', AllBlocks.FLUID_VALVE.get())
                .define('C', pipe)
                .unlockedBy("has_wellhead", has(PacerBlocks.WELLHEAD_FLANGE.get()))
                .save(out, ModernIndustry.asResource("pressure_relief_valve"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, PacerBlocks.FLASH_EXCHANGER.get(), 1)
                .pattern("CSC").pattern("HXH").pattern("CSC")
                .define('C', AllItems.COPPER_SHEET.get())
                .define('S', AllItems.STURDY_SHEET.get())
                .define('H', PacerBlocks.HEAT_EXCHANGER.get())
                .define('X', component)
                .unlockedBy("has_heat_exchanger", has(PacerBlocks.HEAT_EXCHANGER.get()))
                .save(out, ModernIndustry.asResource("flash_exchanger"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, PacerBlocks.THERMAL_ACCUMULATOR.get(), 1)
                .pattern("LSL").pattern("BTB").pattern("LSL")
                .define('L', liner)
                .define('S', AllItems.STURDY_SHEET.get())
                .define('B', AllItems.BRASS_SHEET.get())
                .define('T', AllBlocks.FLUID_TANK.get())
                .unlockedBy("has_cavity_liner", has(liner))
                .save(out, ModernIndustry.asResource("thermal_accumulator"));
    }

    private void buildMachineRecipes(RecipeOutput out) {
        // Andesite tier: Hydraulic Press (fluid-powered forging press)
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.HYDRAULIC_PRESS.get())
                .pattern("ISI")
                .pattern("PCP")
                .pattern("IHI")
                .define('I', AllItems.IRON_SHEET.get())
                .define('S', AllBlocks.SHAFT.get())
                .define('P', AllBlocks.FLUID_PIPE.get())
                .define('C', AllBlocks.ANDESITE_CASING.get())
                .define('H', AllBlocks.COGWHEEL.get())
                .unlockedBy("has_andesite_casing", has(AllBlocks.ANDESITE_CASING.get()))
                .save(out, ModernIndustry.asResource("hydraulic_press"));

        // Andesite tier: Centrifuge
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.CENTRIFUGE.get())
                .pattern("IGI")
                .pattern("SCS")
                .pattern("IHI")
                .define('I', AllItems.IRON_SHEET.get())
                .define('G', Items.GLASS)
                .define('S', AllBlocks.SHAFT.get())
                .define('C', AllBlocks.ANDESITE_CASING.get())
                .define('H', AllBlocks.COGWHEEL.get())
                .unlockedBy("has_andesite_casing", has(AllBlocks.ANDESITE_CASING.get()))
                .save(out, ModernIndustry.asResource("centrifuge"));

        // Copper tier: Electrolyzer
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.ELECTROLYZER.get())
                .pattern("CGC")
                .pattern("PTS")
                .pattern("CKC")
                .define('C', AllItems.COPPER_SHEET.get())
                .define('G', Items.GLASS)
                .define('P', AllBlocks.FLUID_PIPE.get())
                .define('T', AllBlocks.FLUID_TANK.get())
                .define('S', AllBlocks.SHAFT.get())
                .define('K', AllBlocks.COPPER_CASING.get())
                .unlockedBy("has_copper_casing", has(AllBlocks.COPPER_CASING.get()))
                .save(out, ModernIndustry.asResource("electrolyzer"));

        // Copper tier: Electrorefining Cell
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.ELECTROREFINING_CELL.get())
                .pattern("IGI")
                .pattern("CTK")
                .pattern("CSC")
                .define('I', AllItems.IRON_SHEET.get())
                .define('G', Items.GLASS)
                .define('C', AllItems.COPPER_SHEET.get())
                .define('T', AllBlocks.FLUID_TANK.get())
                .define('K', AllBlocks.COPPER_CASING.get())
                .define('S', AllBlocks.SHAFT.get())
                .unlockedBy("has_copper_casing", has(AllBlocks.COPPER_CASING.get()))
                .save(out, ModernIndustry.asResource("electrorefining_cell"));

        // Brass tier: Precision Assembler
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.PRECISION_ASSEMBLER.get())
                .pattern("TPT")
                .pattern("BCB")
                .pattern("RSR")
                .define('T', AllItems.ELECTRON_TUBE.get())
                .define('P', AllItems.PRECISION_MECHANISM.get())
                .define('B', AllItems.BRASS_SHEET.get())
                .define('C', AllBlocks.BRASS_CASING.get())
                .define('R', AllItems.COPPER_SHEET.get())
                .define('S', AllBlocks.SHAFT.get())
                .unlockedBy("has_brass_casing", has(AllBlocks.BRASS_CASING.get()))
                .save(out, ModernIndustry.asResource("precision_assembler"));

        // Copper tier: Reaction Vat (open-topped connecting cooling pool, 4x per craft)
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.REACTION_VAT.get(), 4)
                .pattern("C C")
                .pattern("BTB")
                .pattern("CKC")
                .define('C', AllItems.COPPER_SHEET.get())
                .define('B', AllItems.BRASS_SHEET.get())
                .define('T', AllBlocks.FLUID_TANK.get())
                .define('K', AllBlocks.COPPER_CASING.get())
                .unlockedBy("has_copper_casing", has(AllBlocks.COPPER_CASING.get()))
                .save(out, ModernIndustry.asResource("reaction_vat"));

        // Brass tier: Fuel Burner (liquid-fueled Create BoilerHeater)
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.FUEL_BURNER.get())
                .pattern("IGI")
                .pattern("PCP")
                .pattern("BKB")
                .define('I', Items.IRON_BARS)
                .define('G', ModItems.GEAR_BLANK.get())
                .define('P', AllBlocks.FLUID_PIPE.get())
                .define('C', AllBlocks.BRASS_CASING.get())
                .define('B', AllItems.COPPER_SHEET.get())
                .define('K', AllItems.BRASS_SHEET.get())
                .unlockedBy("has_brass_casing", has(AllBlocks.BRASS_CASING.get()))
                .save(out, ModernIndustry.asResource("fuel_burner"));

        // Brass tier: Industrial Turbine (mounts onto Reaction Vat walls)
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.INDUSTRIAL_TURBINE.get())
                .pattern("PMP")
                .pattern("BSG")
                .pattern("PCP")
                .define('P', ModTags.PLATES_IRON)
                .define('M', AllItems.PRECISION_MECHANISM.get())
                .define('B', AllItems.BRASS_SHEET.get())
                .define('S', AllBlocks.SHAFT.get())
                .define('G', ModItems.GEAR_BLANK.get())
                .define('C', AllBlocks.BRASS_CASING.get())
                .unlockedBy("has_brass_casing", has(AllBlocks.BRASS_CASING.get()))
                .save(out, ModernIndustry.asResource("industrial_turbine"));

        // Compact standalone tier: Fuel Engine
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.FUEL_ENGINE.get())
                .pattern("GCG")
                .pattern("BTE")
                .pattern("ISI")
                .define('G', ModItems.GEAR_BLANK.get())
                .define('C', AllBlocks.BRASS_CASING.get())
                .define('B', AllItems.COPPER_SHEET.get())
                .define('T', AllBlocks.FLUID_TANK.get())
                .define('E', AllItems.ELECTRON_TUBE.get())
                .define('I', AllItems.IRON_SHEET.get())
                .define('S', AllBlocks.SHAFT.get())
                .unlockedBy("has_brass_casing", has(AllBlocks.BRASS_CASING.get()))
                .save(out, ModernIndustry.asResource("fuel_engine"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.ENGINE_CYLINDER.get())
                .pattern("CBC")
                .pattern("IPI")
                .pattern(" G ")
                .define('C', AllItems.COPPER_SHEET.get())
                .define('B', AllItems.BRASS_SHEET.get())
                .define('I', ModTags.PLATES_IRON)
                .define('P', net.minecraft.world.level.block.Blocks.PISTON)
                .define('G', ModItems.GEAR_BLANK.get())
                .unlockedBy("has_engine", has(ModBlocks.FUEL_ENGINE.get()))
                .save(out, ModernIndustry.asResource("engine_cylinder"));

        // Portable Fuel Canister (4000 mB pressurized tank item)
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.FUEL_CANISTER.get())
                .pattern(" C ")
                .pattern("GTG")
                .pattern(" B ")
                .define('C', AllItems.COPPER_SHEET.get())
                .define('G', ModItems.GEAR_BLANK.get())
                .define('T', AllBlocks.FLUID_TANK.get())
                .define('B', AllItems.BRASS_SHEET.get())
                .unlockedBy("has_gear_blank", has(ModItems.GEAR_BLANK.get()))
                .save(out, ModernIndustry.asResource("fuel_canister"));
    }
}
