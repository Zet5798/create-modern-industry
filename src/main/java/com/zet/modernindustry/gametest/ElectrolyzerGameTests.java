package com.zet.modernindustry.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.gas.GasFluid;
import com.zet.modernindustry.machine.IndustrialMachineBlock;
import com.zet.modernindustry.machine.electrolyzer.ElectrolyzerBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public class ElectrolyzerGameTests {

    private static final BlockPos BASIN_POS = new BlockPos(2, 2, 2);
    private static final BlockPos HEAD_POS = new BlockPos(2, 4, 2);
    private static final BlockPos MOTOR_POS = new BlockPos(3, 4, 2);
    private static final BlockPos TANK_POS = new BlockPos(2, 5, 2);

    private static ElectrolyzerBlockEntity placeOverBasin(GameTestHelper helper, boolean withBasin, boolean withMotor,
            int waterAmount) {
        if (withBasin) {
            helper.setBlock(BASIN_POS, AllBlocks.BASIN.get().defaultBlockState());
            if (waterAmount > 0) {
                BasinBlockEntity basin = helper.getBlockEntity(BASIN_POS);
                basin.getTanks().getFirst().getPrimaryHandler()
                        .fill(new FluidStack(Fluids.WATER, waterAmount), FluidAction.EXECUTE);
            }
        }
        helper.setBlock(HEAD_POS, ModBlocks.ELECTROLYZER.get().defaultBlockState()
                .setValue(IndustrialMachineBlock.FACING, Direction.NORTH)
                .setValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS, Direction.Axis.X));
        if (withMotor) {
            helper.setBlock(MOTOR_POS, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                    .setValue(DirectionalKineticBlock.FACING, Direction.WEST));
        }
        return helper.getBlockEntity(HEAD_POS);
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public void waterElectrolysisOverBasin(GameTestHelper helper) {
        ElectrolyzerBlockEntity head = placeOverBasin(helper, true, true, 1000);
        BasinBlockEntity basin = helper.getBlockEntity(BASIN_POS);

        helper.succeedWhen(() -> {
            IFluidHandler up = head.getFluidHandler(Direction.UP);
            helper.assertTrue(up != null && up.getTanks() == 2, "UP must expose 2 gas tanks");
            helper.assertTrue(head.getFluidHandler(Direction.DOWN) == null, "DOWN must not expose gas tanks");
            FluidStack h2 = up.getFluidInTank(0);
            FluidStack o2 = up.getFluidInTank(1);
            helper.assertTrue(h2.getFluid() == fluid(ModFluids.HYDROGEN) && h2.getAmount() == 1000,
                    "Expected 1000 mB H2, got " + h2);
            helper.assertTrue(o2.getFluid() == fluid(ModFluids.OXYGEN) && o2.getAmount() == 500,
                    "Expected 500 mB O2, got " + o2);
            helper.assertTrue(GasFluid.isGas(h2) && GasFluid.isGas(o2), "Outputs must be gas-tagged");
            helper.assertTrue(basin.getTanks().getFirst().getPrimaryHandler().isEmpty(), "Basin water must be drained");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 420)
    public void brineElectrolysisSplitsGasUpAndCausticDown(GameTestHelper helper) {
        ElectrolyzerBlockEntity head = placeOverBasin(helper, true, true, 1000);
        BasinBlockEntity basin = helper.getBlockEntity(BASIN_POS);
        basin.getInputInventory().insertItem(0, new ItemStack(ModItems.SALT.get()), false);

        helper.succeedWhen(() -> {
            IFluidHandler up = head.getFluidHandler(Direction.UP);
            FluidStack h2 = up.getFluidInTank(0);
            FluidStack cl2 = up.getFluidInTank(1);
            FluidStack caustic = basin.getTanks().getSecond().getPrimaryHandler().getFluid();
            helper.assertTrue(h2.getFluid() == fluid(ModFluids.HYDROGEN) && h2.getAmount() == 500,
                    "Expected 500 mB H2 in tank 0, got " + h2);
            helper.assertTrue(cl2.getFluid() == fluid(ModFluids.CHLORINE) && cl2.getAmount() == 500,
                    "Expected 500 mB Cl2 in tank 1, got " + cl2);
            Fluid causticFluid = ModFluids.CAUSTIC_SOLUTION.getSource();
            helper.assertTrue(caustic.getFluid() == causticFluid && caustic.getAmount() == 500,
                    "Expected 500 mB caustic solution in Basin output tank, got " + caustic);
            helper.assertTrue(basin.getInputInventory().getStackInSlot(0).isEmpty(), "Salt must be consumed");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 160)
    public void noBasinMeansNoProgress(GameTestHelper helper) {
        ElectrolyzerBlockEntity head = placeOverBasin(helper, false, true, 0);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(head.getWorkProgress() == 0.0f, "Progress must stay zero without Basin");
            helper.assertValueEqual(head.getWorkspaceWarningTranslationKey(), "tooltip.actor.no_basin",
                    "Missing basin warning key");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 160)
    public void emptyBasinMeansNoProgress(GameTestHelper helper) {
        ElectrolyzerBlockEntity head = placeOverBasin(helper, true, true, 0);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(head.getWorkProgress() == 0.0f, "Progress must stay zero without water");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 180)
    public void fullGasManifoldBlocks(GameTestHelper helper) {
        ElectrolyzerBlockEntity head = placeOverBasin(helper, true, true, 1000);
        head.getOutputTank(0).fill(new FluidStack(fluid(ModFluids.HYDROGEN), 4000), FluidAction.EXECUTE);
        head.getOutputTank(1).fill(new FluidStack(fluid(ModFluids.OXYGEN), 4000), FluidAction.EXECUTE);
        BasinBlockEntity basin = helper.getBlockEntity(BASIN_POS);

        helper.runAfterDelay(80, () -> {
            helper.assertTrue(head.getWorkProgress() == 0.0f, "Progress must stay zero when gas tanks full");
            helper.assertTrue(basin.getTanks().getFirst().getPrimaryHandler().getFluidAmount() == 1000,
                    "Water must not be consumed while gas tanks are full");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public void hydrogenMovesIntoCreateTank(GameTestHelper helper) {
        ElectrolyzerBlockEntity head = placeOverBasin(helper, true, true, 1000);
        helper.setBlock(TANK_POS, AllBlocks.FLUID_TANK.get().defaultBlockState());

        helper.succeedWhen(() -> {
            FluidStack h2 = head.getFluidHandler(Direction.UP).drain(new FluidStack(fluid(ModFluids.HYDROGEN), 1000),
                    FluidAction.EXECUTE);
            helper.assertTrue(h2.getAmount() == 1000, "Waiting for hydrogen output");
            IFluidHandler target = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
                    helper.absolutePos(TANK_POS), Direction.DOWN);
            helper.assertTrue(target.fill(h2, FluidAction.EXECUTE) == 1000, "Create tank did not accept hydrogen");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 420)
    public void sidePortIsolationSeparatesGases(GameTestHelper helper) {
        ElectrolyzerBlockEntity head = placeOverBasin(helper, true, true, 1000);
        BasinBlockEntity basin = helper.getBlockEntity(BASIN_POS);
        basin.getInputInventory().insertItem(0, new ItemStack(ModItems.SALT.get()), false);

        // FACING = NORTH -> BACK = SOUTH, LEFT (CCW of NORTH) = WEST, FRONT = NORTH, RIGHT (CW of NORTH) = EAST
        helper.succeedWhen(() -> {
            IFluidHandler back = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
                    helper.absolutePos(HEAD_POS), Direction.SOUTH);
            IFluidHandler left = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
                    helper.absolutePos(HEAD_POS), Direction.WEST);
            IFluidHandler front = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
                    helper.absolutePos(HEAD_POS), Direction.NORTH);
            IFluidHandler right = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
                    helper.absolutePos(HEAD_POS), Direction.EAST);
            IFluidHandler up = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
                    helper.absolutePos(HEAD_POS), Direction.UP);
            IFluidHandler down = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
                    helper.absolutePos(HEAD_POS), Direction.DOWN);

            helper.assertTrue(down == null, "DOWN must reject fluid capability");
            helper.assertTrue(up != null && up.getTanks() == 2, "UP must expose both gas tanks");
            helper.assertTrue(back != null && back.getTanks() == 1 && left != null && left.getTanks() == 1,
                    "BACK and LEFT must each expose 1 tank (Hydrogen only)");
            helper.assertTrue(front != null && front.getTanks() == 1 && right != null && right.getTanks() == 1,
                    "FRONT and RIGHT must each expose 1 tank (Oxygen/Chlorine only)");

            FluidStack h2Back = back.getFluidInTank(0);
            FluidStack cl2Front = front.getFluidInTank(0);
            helper.assertTrue(h2Back.getFluid() == fluid(ModFluids.HYDROGEN) && h2Back.getAmount() == 500,
                    "Expected 500 mB Hydrogen on BACK/LEFT port, got " + h2Back);
            helper.assertTrue(left.getFluidInTank(0).getFluid() == fluid(ModFluids.HYDROGEN),
                    "Expected Hydrogen on LEFT port");
            helper.assertTrue(cl2Front.getFluid() == fluid(ModFluids.CHLORINE) && cl2Front.getAmount() == 500,
                    "Expected 500 mB Chlorine on FRONT/RIGHT port, got " + cl2Front);
            helper.assertTrue(right.getFluidInTank(0).getFluid() == fluid(ModFluids.CHLORINE),
                    "Expected Chlorine on RIGHT port");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public void saltMixingRecipeLoaded(GameTestHelper helper) {
        helper.assertTrue(helper.getLevel().getRecipeManager()
                        .byKey(ModernIndustry.asResource("salt")).isPresent(),
                "Salt mixing recipe modernindustry:salt is missing");
        helper.succeed();
    }

    private static Fluid fluid(
            com.tterrag.registrate.util.entry.FluidEntry<com.simibubi.create.content.fluids.VirtualFluid> entry) {
        return entry.getSource();
    }
}
