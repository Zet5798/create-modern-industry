package com.zet.modernindustry.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.machine.IndustrialMachineBlock;
import com.zet.modernindustry.machine.precisionassembler.AssemblerMotion;
import com.zet.modernindustry.machine.precisionassembler.PrecisionAssemblerBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public class ModernProcessingGameTests {

    private static final BlockPos BASIN_POS = new BlockPos(2, 2, 2);
    private static final BlockPos ACTOR_POS = new BlockPos(2, 4, 2);
    private static final BlockPos MOTOR_POS = new BlockPos(3, 4, 2);

    private static BasinBlockEntity placeActorOverBasin(GameTestHelper helper, Block actor) {
        helper.setBlock(BASIN_POS, AllBlocks.BASIN.get().defaultBlockState());
        helper.setBlock(ACTOR_POS, actor.defaultBlockState()
                .setValue(IndustrialMachineBlock.FACING, Direction.NORTH)
                .setValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS, Direction.Axis.X));
        helper.setBlock(MOTOR_POS, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST));
        return helper.getBlockEntity(BASIN_POS);
    }

    @GameTest(template = "empty", timeoutTicks = 240)
    public void centrifugeCopperSulfateOverBasin(GameTestHelper helper) {
        BasinBlockEntity basin = placeActorOverBasin(helper, ModBlocks.CENTRIFUGE.get());
        Fluid sulfate = ModFluids.COPPER_SULFATE_SOLUTION.getSource();
        basin.getTanks().getFirst().getPrimaryHandler().fill(new FluidStack(sulfate, 500), FluidAction.EXECUTE);

        helper.succeedWhen(() -> {
            ItemStack out = basin.getOutputInventory().getStackInSlot(0);
            FluidStack water = basin.getTanks().getSecond().getPrimaryHandler().getFluid();
            helper.assertTrue(out.is(AllItems.COPPER_NUGGET.get()) && out.getCount() == 1,
                    "Expected copper nugget in Basin output, got " + out);
            helper.assertTrue(water.getFluid() == Fluids.WATER && water.getAmount() == 250,
                    "Expected 250 mB water in Basin output tank, got " + water);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 260)
    public void centrifugeCausticRecoversSaltOverBasin(GameTestHelper helper) {
        BasinBlockEntity basin = placeActorOverBasin(helper, ModBlocks.CENTRIFUGE.get());
        Fluid caustic = ModFluids.CAUSTIC_SOLUTION.getSource();
        basin.getTanks().getFirst().getPrimaryHandler().fill(new FluidStack(caustic, 500), FluidAction.EXECUTE);

        helper.succeedWhen(() -> {
            ItemStack out = basin.getOutputInventory().getStackInSlot(0);
            FluidStack water = basin.getTanks().getSecond().getPrimaryHandler().getFluid();
            helper.assertTrue(out.is(ModItems.SALT.get()) && out.getCount() == 1,
                    "Expected salt recovered in Basin output, got " + out);
            helper.assertTrue(water.getFluid() == Fluids.WATER && water.getAmount() == 250,
                    "Expected 250 mB water in Basin output tank, got " + water);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 220)
    public void assemblerTracksTheActualComponents(GameTestHelper helper) {
        BasinBlockEntity basin = placeActorOverBasin(helper, ModBlocks.PRECISION_ASSEMBLER.get());
        PrecisionAssemblerBlockEntity gantry = helper.getBlockEntity(ACTOR_POS);
        var registries = helper.getLevel().registryAccess();
        basin.getTanks().getFirst().getPrimaryHandler().fill(
                new FluidStack((Fluid) ModFluids.HYDROGEN.getSource(), 250), FluidAction.EXECUTE);
        basin.getInputInventory().insertItem(0, new ItemStack(AllItems.COPPER_SHEET.get()), false);
        basin.getInputInventory().insertItem(1, new ItemStack(ModItems.GEAR_BLANK.get()), false);
        basin.getInputInventory().insertItem(2, new ItemStack(AllItems.ELECTRON_TUBE.get()), false);
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(gantry.isActivelyProcessing(), "Gantry has not started an assembly");
            var copy = new PrecisionAssemblerBlockEntity(gantry.getType(), gantry.getBlockPos(), gantry.getBlockState());
            copy.setLevel(helper.getLevel());
            copy.readClient(gantry.writeClient(new CompoundTag(), registries), registries);
            helper.assertTrue(copy.getAssemblyPart(0).is(AllItems.COPPER_SHEET.get())
                            && copy.getAssemblyPart(1).is(ModItems.GEAR_BLANK.get())
                            && copy.getAssemblyPart(2).is(AllItems.ELECTRON_TUBE.get()),
                    "Client must see the actual copper sheet, blank and tube");
        });
        helper.runAfterDelay(190, () -> {
            helper.assertTrue(basin.getOutputInventory().getStackInSlot(0).is(ModItems.INDUSTRIAL_COMPONENT.get()),
                    "Assembly must finish");
            for (int i = 0; i < 3; i++)
                helper.assertTrue(gantry.getAssemblyPart(i).isEmpty(), "Ghost component left after assembly");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 10)
    public void assemblerMotionFollowsRecipe(GameTestHelper helper) {
        var motion = new AssemblerMotion();
        float[] progress = { .10f, .33f, .57f };
        for (int i = 0; i < progress.length; i++) {
            motion.sample(progress[i], 3);
            helper.assertTrue(motion.step() == i && motion.holding() && !motion.showOutput(),
                    "Wrong component in gripper at step " + i);
        }
        motion.sample(.85f, 3);
        helper.assertTrue(motion.showOutput(), "Show the finished part after joining");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 280)
    public void assemblerUsesHydrogenFromSideVial(GameTestHelper helper) {
        BasinBlockEntity basin = placeActorOverBasin(helper, ModBlocks.PRECISION_ASSEMBLER.get());
        PrecisionAssemblerBlockEntity gantry = helper.getBlockEntity(ACTOR_POS);
        Fluid hydrogen = ModFluids.HYDROGEN.getSource();
        gantry.getFluidHandler().fill(new FluidStack(hydrogen, 250), FluidAction.EXECUTE);
        basin.getInputInventory().insertItem(0, new ItemStack(AllItems.IRON_SHEET.get()), false);
        basin.getInputInventory().insertItem(1, new ItemStack(ModItems.GEAR_BLANK.get()), false);
        basin.getInputInventory().insertItem(2, new ItemStack(AllItems.ELECTRON_TUBE.get()), false);

        helper.succeedWhen(() -> {
            ItemStack out = basin.getOutputInventory().getStackInSlot(0);
            helper.assertTrue(out.is(ModItems.INDUSTRIAL_COMPONENT.get()) && out.getCount() == 1,
                    "Expected Industrial Component in Basin output, got " + out);
            helper.assertTrue(gantry.getFluidHandler().getFluidInTank(0).isEmpty(),
                    "Hydrogen must be consumed from side vial");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 280)
    public void assemblerUsesHydrogenFromBasin(GameTestHelper helper) {
        BasinBlockEntity basin = placeActorOverBasin(helper, ModBlocks.PRECISION_ASSEMBLER.get());
        Fluid hydrogen = ModFluids.HYDROGEN.getSource();
        basin.getTanks().getFirst().getPrimaryHandler().fill(new FluidStack(hydrogen, 250), FluidAction.EXECUTE);
        basin.getInputInventory().insertItem(0, new ItemStack(AllItems.COPPER_SHEET.get()), false);
        basin.getInputInventory().insertItem(1, new ItemStack(ModItems.GEAR_BLANK.get()), false);
        basin.getInputInventory().insertItem(2, new ItemStack(AllItems.ELECTRON_TUBE.get()), false);

        helper.succeedWhen(() -> {
            ItemStack out = basin.getOutputInventory().getStackInSlot(0);
            helper.assertTrue(out.is(ModItems.INDUSTRIAL_COMPONENT.get()) && out.getCount() == 1,
                    "Expected Industrial Component using Basin hydrogen, got " + out);
            helper.assertTrue(basin.getTanks().getFirst().getPrimaryHandler().isEmpty(),
                    "Hydrogen must be consumed from Basin");
        });
    }
}
