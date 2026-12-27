package com.zet.modernindustry.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.EngineCylinderBlock;
import com.zet.modernindustry.power.FuelEngineBlock;
import com.zet.modernindustry.power.FuelEngineBlockEntity;
import com.zet.modernindustry.power.ReactionVatBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public class RadialEngineGameTests {
    private static final BlockPos HUB = new BlockPos(2, 1, 2);

    private static FuelEngineBlockEntity engine(GameTestHelper h) {
        h.setBlock(HUB, ModBlocks.FUEL_ENGINE.get().defaultBlockState()
                .setValue(FuelEngineBlock.FACING, Direction.NORTH));
        FuelEngineBlockEntity be = h.getBlockEntity(HUB);
        be.getTank().fill(ReactionVatBlockEntity.syntheticStack(1000), FluidAction.EXECUTE);
        return be;
    }

    private static void mount(GameTestHelper h, Direction side) {
        h.setBlock(HUB.relative(side), ModBlocks.ENGINE_CYLINDER.get().defaultBlockState()
                .setValue(EngineCylinderBlock.FACING, side));
    }

    private static void expectPower(GameTestHelper h, FuelEngineBlockEntity engine, int expected) {
        float actual = engine.getGeneratedSpeed() * engine.calculateAddedStressCapacity();
        h.assertTrue(Math.abs(actual - expected) < .1f, "Expected " + expected + " SU, got " + actual);
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void radialPairsAndFuelBudget(GameTestHelper h) {
        var be = engine(h);
        mount(h, Direction.SOUTH);
        h.setBlock(HUB.west(), ModBlocks.ENGINE_CYLINDER.get().defaultBlockState()
                .setValue(EngineCylinderBlock.FACING, Direction.EAST));
        be.refreshPowerState();
        expectPower(h, be, 1024);
        mount(h, Direction.EAST);
        mount(h, Direction.UP);
        be.refreshPowerState();
        expectPower(h, be, 3072);
        mount(h, Direction.WEST);
        mount(h, Direction.DOWN);
        be.refreshPowerState();
        expectPower(h, be, 6144);
        h.runAfterDelay(20, () -> {
            int amount = be.getStoredFluid().getAmount();
            h.assertTrue(amount >= 973 && amount <= 977, "Five firing chambers must use 25 mB over 20 ticks, got " + amount);
            h.setBlock(HUB.west(), Blocks.AIR);
            h.setBlock(HUB.below(), Blocks.AIR);
        });
        h.runAfterDelay(35, () -> {
            expectPower(h, be, 3072);
            be.getTank().drain(1000, FluidAction.EXECUTE);
            be.getTank().fill(new FluidStack((net.minecraft.world.level.material.Fluid) ModFluids.HYDROGEN.getSource(), 100), FluidAction.EXECUTE);
            be.refreshPowerState();
            expectPower(h, be, 256);
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 120)
    public static void radialIntakeAndShaft(GameTestHelper h) {
        var be = engine(h);
        mount(h, Direction.UP);
        h.setBlock(HUB.north(), AllBlocks.SHAFT.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS, Direction.Axis.Z));
        h.setBlock(HUB.above(2), AllBlocks.ENCASED_FAN.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.DOWN));
        h.setBlock(HUB.above(3), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.DOWN));
        SmartBlockEntity motor = h.getBlockEntity(HUB.above(3));
        motor.getBehaviour(ScrollValueBehaviour.TYPE).setValue(32);
        h.runAfterDelay(25, () -> {
            expectPower(h, be, 2560);
            KineticBlockEntity shaft = h.getBlockEntity(HUB.north());
            h.assertTrue(Math.abs(shaft.getSpeed()) == 32, "Cylinder must drive a real shaft at the original RPM");
            motor.getBehaviour(ScrollValueBehaviour.TYPE).setValue(-32);
        });
        h.runAfterDelay(45, () -> {
            expectPower(h, be, 2048);
            motor.getBehaviour(ScrollValueBehaviour.TYPE).setValue(16);
        });
        h.runAfterDelay(65, () -> {
            expectPower(h, be, 2048);
            h.setBlock(HUB.above(), Blocks.AIR);
        });
        h.runAfterDelay(85, () -> {
            expectPower(h, be, 1024);
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void cylinderDoesNotSurviveAsPhantomPower(GameTestHelper h) {
        var be = engine(h);
        mount(h, Direction.WEST);
        be.refreshPowerState();
        var registries = h.getLevel().registryAccess();
        CompoundTag tag = be.saveWithFullMetadata(registries);
        h.setBlock(HUB.west(), Blocks.AIR);
        be.loadWithComponents(tag, registries);
        h.runAfterDelay(2, () -> {
            expectPower(h, be, 1024);
            h.assertTrue(be.getCylinderMask() == 0, "A loaded engine must inspect its current neighbours");
            h.succeed();
        });
    }

    @GameTest(template = "radial", timeoutTicks = 100)
    public static void radialFullNetwork(GameTestHelper h) {
        BlockPos center = new BlockPos(3, 3, 2);
        h.setBlock(center, ModBlocks.FUEL_ENGINE.get().defaultBlockState()
                .setValue(FuelEngineBlock.FACING, Direction.NORTH));
        FuelEngineBlockEntity engine = h.getBlockEntity(center);
        engine.getTank().fill(ReactionVatBlockEntity.syntheticStack(1000), FluidAction.EXECUTE);
        h.setBlock(center.north(), AllBlocks.SHAFT.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS, Direction.Axis.Z));
        for (Direction side : new Direction[] { Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST }) {
            h.setBlock(center.relative(side), ModBlocks.ENGINE_CYLINDER.get().defaultBlockState()
                    .setValue(EngineCylinderBlock.FACING, side));
            h.setBlock(center.relative(side, 2), AllBlocks.ENCASED_FAN.get().defaultBlockState()
                    .setValue(DirectionalKineticBlock.FACING, side.getOpposite()));
            BlockPos pos = center.relative(side, 3);
            h.setBlock(pos, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                    .setValue(DirectionalKineticBlock.FACING, side.getOpposite()));
            SmartBlockEntity motor = h.getBlockEntity(pos);
            motor.getBehaviour(ScrollValueBehaviour.TYPE).setValue(32);
        }
        h.runAfterDelay(30, () -> {
            h.assertTrue(engine.hasNetwork() && engine.getOrCreateNetwork().getActualCapacityOf(engine) == 8192,
                    "Four intakes should register 8192 SU with Create, got " + engine.getOutputSu());
            h.setBlock(center.above(2), Blocks.AIR);
            h.setBlock(center.west(), Blocks.AIR);
        });
        h.runAfterDelay(50, () -> {
            // Four chambers, one balanced pair, two intakes.
            h.assertTrue(engine.getOrCreateNetwork().getActualCapacityOf(engine) == 5632,
                    "Network did not refresh after losing a cylinder and a separate fan");
            engine.getTank().drain(1000, FluidAction.EXECUTE);
            h.succeed();
        });
    }
}
