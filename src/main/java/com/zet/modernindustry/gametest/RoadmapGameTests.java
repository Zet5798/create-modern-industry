package com.zet.modernindustry.gametest;

import java.util.List;

import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.machine.recipe.AbstractIndustrialRecipe;
import com.zet.modernindustry.power.FuelCanisterItem;
import com.zet.modernindustry.power.FuelEngineBlock;
import com.zet.modernindustry.power.FuelEngineBlockEntity;
import com.zet.modernindustry.power.ReactionVatBlock;
import com.zet.modernindustry.power.ReactionVatBlockEntity;
import com.zet.modernindustry.power.VatCoolingRecipe;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.ModRecipeTypes;
import com.zet.modernindustry.registry.ModTags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public class RoadmapGameTests {

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void p1VanillaAndCreateRecipesLoaded(GameTestHelper helper) {
        var mgr = helper.getLevel().getRecipeManager();
        for (String path : List.of(
                "hydraulic_press/bulk_iron_sheets",
                "hydraulic_press/bulk_copper_sheets",
                "hydraulic_press/oxygen_roast_gold",
                "hydraulic_press/oxygen_roast_zinc",
                "hydraulic_press/sturdy_sheet",
                "electrorefining/gold_ingot",
                "electrorefining/caustic_gold_ingot",
                "electrorefining/zinc_ingot",
                "electrorefining/caustic_zinc_ingot",
                "centrifuge/gravel_washing",
                "centrifuge/soul_sand_sifting",
                "centrifuge/mud_separation",
                "centrifuge/magma_cream_separation",
                "centrifuge/leather_tanning",
                "precision_assembler/precision_mechanism",
                "precision_assembler/bulk_electron_tubes",
                "vat_cooling/synthetic_fuel",
                "vat_cooling/steam_condensation",
                "steam",
                "fuel_burner",
                "chlorine_bleach_wool",
                "caustic_paper_pulp",
                "fuel_canister")) {
            helper.assertTrue(mgr.byKey(ModernIndustry.asResource(path)).isPresent(),
                    "Missing P1/P2 recipe: modernindustry:" + path);
        }

        // Verify chance metadata parsed on gravel washing.
        var gravel = mgr.byKey(ModernIndustry.asResource("centrifuge/gravel_washing")).orElseThrow();
        AbstractIndustrialRecipe r = (AbstractIndustrialRecipe) gravel.value();
        helper.assertTrue(r.getItemResults().size() == 3, "Expected 3 gravel washing outputs");
        helper.assertTrue(Math.abs(r.getItemChance(1) - 0.35f) < 0.01f, "Expected 0.35 iron nugget chance");
        helper.assertTrue(Math.abs(r.getItemChance(2) - 0.15f) < 0.01f, "Expected 0.15 clay ball chance");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void p2DataDrivenVatCoolingAndTagsLoaded(GameTestHelper helper) {
        var coolingType = ModRecipeTypes.VAT_COOLING.<VatCoolingRecipe>getTypeAs();
        var recipes = helper.getLevel().getRecipeManager().getAllRecipesFor(coolingType);
        helper.assertTrue(!recipes.isEmpty(), "Expected at least 1 vat_cooling recipe");

        Fluid steam = ModFluids.STEAM.getSource();
        Fluid syn = ModFluids.SYNTHETIC_FUEL.getSource();
        Fluid h2 = ModFluids.HYDROGEN.getSource();
        helper.assertTrue(steam.defaultFluidState().is(ModTags.TURBINE_FUELS),
                "Steam must be in #modernindustry:turbine_fuels");
        helper.assertTrue(steam.defaultFluidState().is(ModTags.GASES),
                "Steam must be in #modernindustry:gas");
        helper.assertTrue(syn.defaultFluidState().is(ModTags.ENGINE_FUELS),
                "Synthetic fuel must be in #modernindustry:engine_fuels");
        helper.assertTrue(h2.defaultFluidState().is(ModTags.ENGINE_FUELS),
                "Hydrogen must be in #modernindustry:engine_fuels");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void p3DisplaySourcesComparatorsAndCanister(GameTestHelper helper) {
        helper.assertTrue(!DisplaySource.getAll(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1))).isEmpty()
                || !DisplaySource.BY_BLOCK.get(ModBlocks.REACTION_VAT.get()).isEmpty(),
                "Reaction Vat must have a Create DisplaySource bound");
        helper.assertTrue(!DisplaySource.BY_BLOCK.get(ModBlocks.FUEL_BURNER.get()).isEmpty(),
                "Fuel Burner must have a Create DisplaySource bound");
        helper.assertTrue(!DisplaySource.BY_BLOCK.get(ModBlocks.INDUSTRIAL_TURBINE.get()).isEmpty(),
                "Industrial Turbine must have a Create DisplaySource bound");
        helper.assertTrue(!DisplaySource.BY_BLOCK.get(ModBlocks.FUEL_ENGINE.get()).isEmpty(),
                "Fuel Engine must have a Create DisplaySource bound");

        // Comparator outputs on Reaction Vat & Fuel Engine
        BlockPos vatPos = new BlockPos(1, 1, 1);
        helper.setBlock(vatPos, ModBlocks.REACTION_VAT.get().defaultBlockState());
        ReactionVatBlockEntity vat = helper.getBlockEntity(vatPos);
        helper.assertTrue(helper.getBlockState(vatPos).getAnalogOutputSignal(helper.getLevel(),
                helper.absolutePos(vatPos)) == 0, "Empty vat comparator must be 0");
        vat.getFluidHandler().fill(ReactionVatBlockEntity.syntheticStack(4000), FluidAction.EXECUTE);
        helper.assertTrue(helper.getBlockState(vatPos).getAnalogOutputSignal(helper.getLevel(),
                helper.absolutePos(vatPos)) == 15, "Full vat comparator must be 15");

        BlockPos engPos = new BlockPos(2, 1, 1);
        helper.setBlock(engPos, ModBlocks.FUEL_ENGINE.get().defaultBlockState()
                .setValue(FuelEngineBlock.FACING, Direction.NORTH));
        FuelEngineBlockEntity eng = helper.getBlockEntity(engPos);
        helper.assertTrue(helper.getBlockState(engPos).getAnalogOutputSignal(helper.getLevel(),
                helper.absolutePos(engPos)) == 0, "Empty engine comparator must be 0");

        // Fuel Canister capability round-trip
        ItemStack canister = new ItemStack(ModItems.FUEL_CANISTER.get());
        IFluidHandlerItem itemCap = canister.getCapability(Capabilities.FluidHandler.ITEM);
        helper.assertTrue(itemCap != null, "Expected FluidHandler.ITEM on Fuel Canister");
        int filled = itemCap.fill(ReactionVatBlockEntity.syntheticStack(2000), FluidAction.EXECUTE);
        helper.assertTrue(filled == 2000, "Expected canister to store 2000 mB, got " + filled);
        helper.assertTrue(FuelCanisterItem.getStored(canister).getAmount() == 2000,
                "Expected canister DataComponent to persist 2000 mB");

        // Fill empty engine from canister
        int pushed = eng.getTank().fill(itemCap.drain(1000, FluidAction.EXECUTE), FluidAction.EXECUTE);
        helper.assertTrue(pushed == 1000, "Expected engine to accept 1000 mB from canister");
        helper.assertTrue(helper.getBlockState(engPos).getAnalogOutputSignal(helper.getLevel(),
                helper.absolutePos(engPos)) == 15, "Full engine comparator must be 15");

        // Check advancement tree (building branch removed; electrorefining replaces first_refined_ingot)
        ServerAdvancementManager adv = helper.getLevel().getServer().getAdvancements();
        for (String id : List.of("root", "first_salt", "first_gas", "electrorefining",
                "first_component", "industry_core", "reaction_vat", "volatile_electrolyte",
                "synthetic_fuel", "fuel_burner", "steam_bucket", "industrial_turbine",
                "fuel_engine", "fuel_canister")) {
            helper.assertTrue(adv.get(ModernIndustry.asResource(id)) != null,
                    "Missing advancement: modernindustry:" + id);
        }
        helper.succeed();
    }
}
