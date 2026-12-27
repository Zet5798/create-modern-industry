package com.zet.modernindustry.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.machine.IndustrialMachineBlock;
import com.zet.modernindustry.machine.hydraulicpress.HydraulicPressBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.ModTags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public class Phase5GameTests {

    @GameTest(template = "empty", timeoutTicks = 20)
    public void commonTagsArePopulated(GameTestHelper helper) {
        helper.assertTrue(new ItemStack(Items.IRON_INGOT).is(ModTags.INGOTS_IRON),
                "Vanilla iron ingot must be in c:ingots/iron");
        helper.assertTrue(new ItemStack(Items.COPPER_INGOT).is(ModTags.INGOTS_COPPER),
                "Vanilla copper ingot must be in c:ingots/copper");
        helper.assertTrue(new ItemStack(AllItems.IRON_SHEET.get()).is(ModTags.PLATES_IRON),
                "Create iron sheet must be in c:plates/iron");
        helper.assertTrue(new ItemStack(AllItems.COPPER_SHEET.get()).is(ModTags.PLATES_COPPER),
                "Create copper sheet must be in c:plates/copper");
        helper.assertTrue(new ItemStack(AllItems.IRON_SHEET.get()).is(ModTags.PLATES),
                "Create iron sheet must be in c:plates");
        helper.assertTrue(new ItemStack(ModItems.GEAR_BLANK.get()).is(ModTags.GEARS),
                "Gear blank must be in c:gears");
        helper.assertTrue(new ItemStack(net.minecraft.world.level.block.Blocks.GRAY_CONCRETE)
                        .is(ModTags.PACER_CONCRETE_BACKING_ITEM)
                        && new ItemStack(net.minecraft.world.level.block.Blocks.LIGHT_BLUE_CONCRETE)
                        .is(ModTags.PACER_CONCRETE_BACKING_ITEM),
                "Vanilla concrete blocks must be in modernindustry:pacer_concrete_backing item tag");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public void badConfigValuesClamp(GameTestHelper helper) {
        helper.assertValueEqual(ModConfig.clampSpeed(-5.0), 0.0, "negative speed clamps to 0");
        helper.assertValueEqual(ModConfig.clampSpeed(1000.0), 64.0, "huge speed clamps to 64");
        helper.assertValueEqual(ModConfig.clampSpeed(Double.NaN), 1.0, "NaN speed falls back to 1");
        helper.assertValueEqual(ModConfig.clampStressMultiplier(-3.0), 0.0, "negative stress multiplier clamps to 0");
        helper.assertValueEqual(ModConfig.clampStressMultiplier(100.0), 64.0, "huge stress multiplier clamps to 64");
        helper.assertValueEqual(ModConfig.clampStressMultiplier(Double.POSITIVE_INFINITY), 0.0,
                "infinite stress multiplier clamps to 0");
        helper.assertValueEqual(ModConfig.clampStressImpact(-1.0, 1024.0), 0.0, "negative stress impact clamps to 0");
        helper.assertValueEqual(ModConfig.clampStressImpact(99999.0, 1024.0), 1024.0,
                "huge stress impact clamps to machine max");
        helper.assertValueEqual(ModConfig.clampChance(-0.5), 0.0f, "negative chance clamps to 0");
        helper.assertValueEqual(ModConfig.clampChance(2.0), 1.0f, "huge chance clamps to 1");
        helper.assertValueEqual(ModConfig.clampChance(Double.NaN), 0.0f, "NaN chance falls back to 0");
        helper.assertValueEqual(ModConfig.clampCopperSulfateAmount(0), 1, "zero sulfate amount clamps to 1");
        helper.assertValueEqual(ModConfig.clampCopperSulfateAmount(99999), 8000, "huge sulfate amount clamps to 8000");
        helper.assertTrue(ModConfig.isRecipeEnabled(ModernIndustry.asResource("unknown/recipe")),
                "Unknown recipes default to enabled");
        helper.assertTrue(ModConfig.isRecipeEnabled(ResourceLocation.withDefaultNamespace("stone")),
                "Non-mod recipes default to enabled");
        helper.assertTrue(ModConfig.isRecipeEnabled(ModernIndustry.asResource("hydraulic_press/water_iron_sheet")),
                "Default recipe toggle is enabled");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 240, batch = "configToggle")
    public void recipeToggleDisablesAndReenables(GameTestHelper helper) {
        BlockPos depotPos = new BlockPos(2, 2, 2);
        BlockPos pressPos = new BlockPos(2, 4, 2);
        BlockPos motorPos = new BlockPos(3, 4, 2);
        helper.setBlock(depotPos, AllBlocks.DEPOT.get().defaultBlockState());
        helper.setBlock(pressPos, ModBlocks.HYDRAULIC_PRESS.get().defaultBlockState()
                .setValue(IndustrialMachineBlock.FACING, Direction.NORTH)
                .setValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS, Direction.Axis.X));
        helper.setBlock(motorPos, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST));

        HydraulicPressBlockEntity press = helper.getBlockEntity(pressPos);
        DepotBlockEntity depot = helper.getBlockEntity(depotPos);
        press.getFluidHandler().fill(new FluidStack(Fluids.WATER, 200), FluidAction.EXECUTE);
        depot.setHeldItem(new ItemStack(Items.COPPER_INGOT));

        ModConfig.RECIPE_WATER_COPPER_SHEET.set(false);
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(depot.getHeldItem().is(Items.COPPER_INGOT),
                    "Disabled recipe must not transform Depot item");
            ModConfig.RECIPE_WATER_COPPER_SHEET.set(true);
            // Re-insert so the Depot re-triggers BeltProcessingBehaviour on the newly enabled recipe.
            depot.setHeldItem(new ItemStack(Items.COPPER_INGOT));
        });
        helper.runAfterDelay(210, () -> {
            helper.assertTrue(depot.getHeldItem().is(AllItems.COPPER_SHEET.get()),
                    "Re-enabled recipe should press copper sheet on Depot, got " + depot.getHeldItem());
            helper.succeed();
        });
    }
}
