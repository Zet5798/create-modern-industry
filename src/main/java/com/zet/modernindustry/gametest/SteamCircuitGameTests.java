package com.zet.modernindustry.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.FuelBurnerBlockEntity;
import com.zet.modernindustry.power.FuelEngineBlock;
import com.zet.modernindustry.power.FuelEngineBlockEntity;
import com.zet.modernindustry.power.IndustrialTurbineBlock;
import com.zet.modernindustry.power.IndustrialTurbineBlockEntity;
import com.zet.modernindustry.power.ReactionVatBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Closed water circuit. The mixer and pumps have external drives, the cooling fan runs on a Fuel Engine. */
@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public class SteamCircuitGameTests {
    private static void motor(ServerLevel level, BlockPos pos, Direction facing) {
        level.setBlockAndUpdate(pos, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, facing));
        var motor = (SmartBlockEntity) level.getBlockEntity(pos);
        motor.getBehaviour(ScrollValueBehaviour.TYPE).setValue(64);
    }

    private static void pump(ServerLevel level, BlockPos pos, Direction flow, Direction drive) {
        level.setBlockAndUpdate(pos, AllBlocks.MECHANICAL_PUMP.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, flow));
        level.setBlockAndUpdate(pos.above(), AllBlocks.COGWHEEL.get().defaultBlockState()
                .setValue(BlockStateProperties.AXIS, flow.getAxis()));
        motor(level, pos.above().relative(drive), drive.getOpposite());
    }

    private static void filter(ServerLevel level, BlockPos pos, Direction direction, ItemStack filter) {
        level.setBlockAndUpdate(pos, AllBlocks.SMART_FLUID_PIPE.get().defaultBlockState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, direction));
        ((SmartBlockEntity) level.getBlockEntity(pos)).getBehaviour(FilteringBehaviour.TYPE).setFilter(filter);
    }

    private static void fan(ServerLevel level, BlockPos basin, boolean on) {
        BlockPos pos = basin.offset(1, 0, 2);
        level.setBlockAndUpdate(pos, on ? AllBlocks.ENCASED_FAN.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.SOUTH) : Blocks.AIR.defaultBlockState());
    }

    /** Basin at (0,0), turbine at (3,0), condenser along the south side. */
    public static void build(ServerLevel level, BlockPos basin, int waterMb) {
        level.setBlockAndUpdate(basin.below(), ModBlocks.FUEL_BURNER.get().defaultBlockState());
        var burner = (FuelBurnerBlockEntity) level.getBlockEntity(basin.below());
        burner.getFluidHandler().fill(ReactionVatBlockEntity.syntheticStack(1000), FluidAction.EXECUTE);
        level.setBlockAndUpdate(basin, AllBlocks.BASIN.get().defaultBlockState());
        level.setBlockAndUpdate(basin.above(2), AllBlocks.MECHANICAL_MIXER.get().defaultBlockState());
        level.setBlockAndUpdate(basin.above(2).east(), AllBlocks.COGWHEEL.get().defaultBlockState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        motor(level, basin.above(3).east(), Direction.DOWN);
        level.setBlockAndUpdate(basin.east(3), ModBlocks.INDUSTRIAL_TURBINE.get().defaultBlockState()
                .setValue(IndustrialTurbineBlock.FACING, Direction.NORTH));
        for (int x = 0; x < 4; x++)
            level.setBlockAndUpdate(basin.offset(x, 0, 3), ModBlocks.REACTION_VAT.get().defaultBlockState());
        level.setBlockAndUpdate(basin.offset(3, 0, 2), ModBlocks.REACTION_VAT.get().defaultBlockState());
        filter(level, basin.east(), Direction.EAST, new ItemStack(ModFluids.STEAM_BUCKET.get()));
        filter(level, basin.south(2), Direction.NORTH, new ItemStack(Items.WATER_BUCKET));
        pump(level, basin.east(2), Direction.EAST, Direction.EAST);
        pump(level, basin.offset(3, 0, 1), Direction.SOUTH, Direction.SOUTH);
        pump(level, basin.south(), Direction.NORTH, Direction.SOUTH);
        fan(level, basin, true);
        BlockPos drive = basin.offset(1, 0, 1);
        level.setBlockAndUpdate(drive, ModBlocks.FUEL_ENGINE.get().defaultBlockState()
                .setValue(FuelEngineBlock.FACING, Direction.SOUTH));
        var engine = (FuelEngineBlockEntity) level.getBlockEntity(drive);
        engine.getTank().fill(ReactionVatBlockEntity.syntheticStack(1000), FluidAction.EXECUTE);
        var bowl = (BasinBlockEntity) level.getBlockEntity(basin);
        bowl.getFilter().setFilter(new ItemStack(ModFluids.STEAM_BUCKET.get()));
        bowl.getTanks().getFirst().getPrimaryHandler().fill(new FluidStack(Fluids.WATER, waterMb), FluidAction.EXECUTE);
        bowl.notifyChangeOfContents();
    }

    @GameTest(template = "empty", timeoutTicks = 3000, batch = "steamCircuit")
    public static void recycleWithoutMakeupWater(GameTestHelper h) {
        var world = h.getLevel();
        var pos = h.absolutePos(new BlockPos(0, 1, 0));
        build(world, pos, 500);
        var turbine = (IndustrialTurbineBlockEntity) world.getBlockEntity(pos.east(3));
        var vat = (ReactionVatBlockEntity) world.getBlockEntity(pos.south(3));
        var bowl = (BasinBlockEntity) world.getBlockEntity(pos);
        h.assertTrue(BasinBlockEntity.getHeatLevelOf(world.getBlockState(pos.below())) == HeatLevel.KINDLED,
                "The Fuel Burner must heat a Create Basin");
        h.runAfterDelay(350, () -> {
            h.assertTrue(turbine.getAllocatedSu() > 0 && turbine.getSteamAmount() > 0,
                    "No steam reached the turbine. Mixer speed " + ((KineticBlockEntity) world.getBlockEntity(pos.above(2))).getSpeed()
                    + ", pump speed " + ((KineticBlockEntity) world.getBlockEntity(pos.east(2))).getSpeed()
                    + ", basin " + bowl.getTanks().getFirst().getPrimaryHandler().getFluid()
                    + ", output " + bowl.getTanks().getSecond().getPrimaryHandler().getFluid());
            h.assertTrue(bowl.getTanks().getFirst().getPrimaryHandler().getFluidAmount() > 0,
                    "No return water. Exhaust " + turbine.getExhaustAmount() + ", vat "
                    + vat.getInputAmount() + "/" + vat.getOutputAmount() + ", " + vat.getCoolingTier());
            fan(world, pos, false);
        });
        h.runAfterDelay(600, () -> {
            h.assertTrue(vat.getInputAmount() > 0 && vat.getInputFluid().getFluid() == ModFluids.SPENT_STEAM.getSource(),
                    "Spent steam should accumulate while the fan is stopped");
            fan(world, pos, true);
        });
        h.runAfterDelay(1800, () -> {
            int returned = bowl.getTanks().getFirst().getPrimaryHandler().getFluidAmount();
            int total = returned + turbine.getSteamAmount() + turbine.getExhaustAmount()
                    + vat.getInputAmount() + vat.getOutputAmount();
            h.assertTrue(total == 500, "Charge changed during circulation: " + total + " mB");
            h.assertTrue(returned > 350 && turbine.getSteamAmount() < 150,
                    "First charge did not return to Basin. Water " + returned + ", turbine " + turbine.getSteamAmount());
        });
        h.runAfterDelay(2650, () -> {
            h.assertTrue(turbine.getSteamAmount() > 250 && turbine.getAllocatedSu() > 0,
                    "The original 500 mB did not produce a second steam batch. Steam " + turbine.getSteamAmount()
                    + ", basin " + bowl.getTanks().getFirst().getPrimaryHandler().getFluidAmount());
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 3000, batch = "steamCircuit")
    public static void bufferedLoopMaintainsRotation(GameTestHelper h) {
        var world = h.getLevel();
        var pos = h.absolutePos(new BlockPos(0, 1, 0));
        build(world, pos, 1000);
        var turbine = (IndustrialTurbineBlockEntity) world.getBlockEntity(pos.east(3));
        var engine = (FuelEngineBlockEntity) world.getBlockEntity(pos.offset(1, 0, 1));
        h.onEachTick(() -> {
            if (h.getTick() < 250)
                return;
            h.assertTrue(engine.getSpeed() != 0 && turbine.getSpeed() != 0 && turbine.getAllocatedSu() > 0,
                    "Fan drive or turbine stopped after startup");
            if (h.getTick() == 2650) {
                // A turbine consumes over 600 mB by now. More than 500 left proves a reboil.
                h.assertTrue(turbine.getSteamAmount() > 500, "Condensate did not top up the live steam buffer");
                h.succeed();
            }
        });
    }
}
