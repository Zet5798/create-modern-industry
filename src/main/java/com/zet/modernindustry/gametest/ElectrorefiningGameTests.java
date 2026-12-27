package com.zet.modernindustry.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.machine.IndustrialMachineBlock;
import com.zet.modernindustry.machine.electrorefining.ElectrorefiningCellBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public class ElectrorefiningGameTests {

    private static final BlockPos BASIN_POS = new BlockPos(2, 2, 2);
    private static final BlockPos HOIST_POS = new BlockPos(2, 4, 2);
    private static final BlockPos MOTOR_POS = new BlockPos(3, 4, 2);

    private static BasinBlockEntity placeHoistOverBasin(GameTestHelper helper, Item input, Fluid fluid, int amount) {
        helper.setBlock(BASIN_POS, AllBlocks.BASIN.get().defaultBlockState());
        helper.setBlock(HOIST_POS, ModBlocks.ELECTROREFINING_CELL.get().defaultBlockState()
                .setValue(IndustrialMachineBlock.FACING, Direction.NORTH)
                .setValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS, Direction.Axis.X));
        helper.setBlock(MOTOR_POS, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST));
        BasinBlockEntity basin = helper.getBlockEntity(BASIN_POS);
        basin.getInputInventory().insertItem(0, new ItemStack(input), false);
        if (amount > 0) {
            basin.getTanks().getFirst().getPrimaryHandler()
                    .fill(new FluidStack(fluid, amount), FluidAction.EXECUTE);
        }
        return basin;
    }

    @GameTest(template = "empty", timeoutTicks = 320)
    public void ironWaterBaseYield(GameTestHelper helper) {
        BasinBlockEntity basin = placeHoistOverBasin(helper, AllItems.CRUSHED_IRON.get(), Fluids.WATER, 250);

        helper.succeedWhen(() -> {
            ItemStack out = basin.getOutputInventory().getStackInSlot(0);
            helper.assertTrue(out.is(Items.IRON_INGOT) && out.getCount() == 1,
                    "Water hoist refining must yield 1 iron ingot, got " + out);
            helper.assertTrue(basin.getTanks().getFirst().getPrimaryHandler().isEmpty(), "Water must be consumed");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 320, batch = "configToggle")
    public void copperCausticBonusYieldAndByproduct(GameTestHelper helper) {
        Fluid caustic = ModFluids.CAUSTIC_SOLUTION.getSource();
        Fluid sulfate = ModFluids.COPPER_SULFATE_SOLUTION.getSource();
        BasinBlockEntity basin = placeHoistOverBasin(helper, AllItems.CRUSHED_COPPER.get(), caustic, 250);
        double previous = ModConfig.ELECTROREFINING_COPPER_BONUS_CHANCE.get();
        int expectedSulfate = ModConfig.ELECTROREFINING_COPPER_SULFATE_AMOUNT.get();
        ModConfig.ELECTROREFINING_COPPER_BONUS_CHANCE.set(1.0);

        helper.succeedWhen(() -> {
            ItemStack out = basin.getOutputInventory().getStackInSlot(0);
            ItemStack bonus = basin.getOutputInventory().getStackInSlot(1);
            int totalCopper = (out.is(Items.COPPER_INGOT) ? out.getCount() : 0)
                    + (bonus.is(Items.COPPER_INGOT) ? bonus.getCount() : 0);
            FluidStack byproduct = basin.getTanks().getSecond().getPrimaryHandler().getFluid();
            if (totalCopper == 2 && FluidStack.isSameFluid(byproduct, new FluidStack(sulfate, 1))
                    && byproduct.getAmount() == expectedSulfate) {
                ModConfig.ELECTROREFINING_COPPER_BONUS_CHANCE.set(previous);
                return;
            }
            helper.assertTrue(false, "Expected 2 copper ingots at 100% bonus chance and " + expectedSulfate
                    + " mB copper sulfate, got " + out + " + " + bonus + " and " + byproduct);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 320, batch = "configToggle")
    public void ironCausticZeroBonusChanceYieldsOne(GameTestHelper helper) {
        Fluid caustic = ModFluids.CAUSTIC_SOLUTION.getSource();
        BasinBlockEntity basin = placeHoistOverBasin(helper, AllItems.CRUSHED_IRON.get(), caustic, 250);
        double previous = ModConfig.ELECTROREFINING_IRON_BONUS_CHANCE.get();
        ModConfig.ELECTROREFINING_IRON_BONUS_CHANCE.set(0.0);

        helper.succeedWhen(() -> {
            if (!basin.getTanks().getFirst().getPrimaryHandler().isEmpty()) {
                helper.assertTrue(false, "Caustic bath not consumed yet");
                return;
            }
            ModConfig.ELECTROREFINING_IRON_BONUS_CHANCE.set(previous);
            ItemStack out = basin.getOutputInventory().getStackInSlot(0);
            ItemStack bonus = basin.getOutputInventory().getStackInSlot(1);
            int totalIron = (out.is(Items.IRON_INGOT) ? out.getCount() : 0)
                    + (bonus.is(Items.IRON_INGOT) ? bonus.getCount() : 0);
            helper.assertTrue(totalIron == 1,
                    "Expected exactly 1 iron ingot at 0% bonus chance, got " + totalIron);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 160)
    public void noWaterMeansNoProgress(GameTestHelper helper) {
        BasinBlockEntity basin = placeHoistOverBasin(helper, AllItems.CRUSHED_IRON.get(), Fluids.WATER, 0);
        ElectrorefiningCellBlockEntity hoist = helper.getBlockEntity(HOIST_POS);
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(hoist.getWorkProgress() == 0.0f, "Progress must stay zero without water");
            helper.assertTrue(basin.getOutputInventory().getStackInSlot(0).isEmpty(), "Output must stay empty");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 160)
    public void fullByproductTankBlocks(GameTestHelper helper) {
        Fluid sulfate = ModFluids.COPPER_SULFATE_SOLUTION.getSource();
        BasinBlockEntity basin = placeHoistOverBasin(helper, AllItems.CRUSHED_COPPER.get(), Fluids.WATER, 250);
        basin.getTanks().getSecond().getPrimaryHandler().fill(new FluidStack(sulfate, 1000), FluidAction.EXECUTE);
        ElectrorefiningCellBlockEntity hoist = helper.getBlockEntity(HOIST_POS);

        helper.runAfterDelay(80, () -> {
            helper.assertTrue(hoist.getWorkProgress() == 0.0f, "Progress must stay zero while Basin output tank full");
            helper.assertTrue(basin.getTanks().getFirst().getPrimaryHandler().getFluidAmount() == 250,
                    "Water must not be consumed");
            helper.succeed();
        });
    }
}
