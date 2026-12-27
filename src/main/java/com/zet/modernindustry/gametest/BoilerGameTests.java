package com.zet.modernindustry.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.FuelBurnerBlockEntity;
import com.zet.modernindustry.power.IndustrialTurbineBlock;
import com.zet.modernindustry.power.IndustrialTurbineBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public class BoilerGameTests {
    private static final BlockPos TANK = new BlockPos(2, 2, 2);

    private static IndustrialTurbineBlockEntity mount(GameTestHelper helper, BlockPos pos, Direction facing) {
        helper.setBlock(pos, ModBlocks.INDUSTRIAL_TURBINE.get().defaultBlockState()
                .setValue(IndustrialTurbineBlock.FACING, facing));
        return helper.getBlockEntity(pos);
    }

    private static void heat(GameTestHelper helper) {
        helper.setBlock(TANK.below(), ModBlocks.FUEL_BURNER.get().defaultBlockState());
        FuelBurnerBlockEntity burner = helper.getBlockEntity(TANK.below());
        burner.getFluidHandler().fill(new FluidStack((Fluid) ModFluids.SYNTHETIC_FUEL.getSource(), 500), FluidAction.EXECUTE);
    }

    private static void supplyWater(GameTestHelper helper) {
        var port = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
                helper.absolutePos(TANK), Direction.WEST);
        helper.assertTrue(port != null && port.fill(new FluidStack(Fluids.WATER, 100), FluidAction.EXECUTE) == 100,
                "Boiler rejected water from the feed port");
    }

    private static void boiler(GameTestHelper helper, int width) {
        for (int x = 0; x < width; x++)
            for (int z = 0; z < width; z++)
                helper.setBlock(TANK.offset(x, 0, z), AllBlocks.FLUID_TANK.get().defaultBlockState());
        helper.runAfterDelay(10, () -> helper.setBlock(TANK.above(), AllBlocks.STEAM_WHISTLE.get().defaultBlockState()));
    }

    @GameTest(template = "empty", timeoutTicks = 70)
    public static void undersizedBoilerWithHeatAndWater(GameTestHelper helper) {
        heat(helper);
        boiler(helper, 1);
        checkIdleWithWater(helper, 1, 1);
    }

    @GameTest(template = "empty", timeoutTicks = 70)
    public static void coldBoilerWithSizeAndWater(GameTestHelper helper) {
        boiler(helper, 2);
        checkIdleWithWater(helper, 4, 0);
    }

    private static void checkIdleWithWater(GameTestHelper helper, int size, int heat) {
        var turbine = mount(helper, TANK.north(), Direction.NORTH);
        helper.runAfterDelay(20, () -> supplyWater(helper));
        helper.runAfterDelay(38, () -> {
            FluidTankBlockEntity tank = helper.getBlockEntity(TANK);
            helper.assertTrue(tank.boiler.isActive() && tank.getTotalTankSize() == size
                            && tank.boiler.getTheoreticalHeatLevel() == heat && tank.boiler.getMaxHeatLevelForWaterSupply() > 0,
                    "Expected water supply, " + size + " tank blocks and " + heat + " heat");
            helper.assertTrue(turbine.getAllocatedSu() == 0 && turbine.getExhaustAmount() == 0,
                    "A cold or undersized boiler supplied power or exhaust");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void shareBoilerHeatAfterCreateEngines(GameTestHelper helper) {
        heat(helper);
        boiler(helper, 2);
        var north = mount(helper, TANK.north(), Direction.NORTH);
        var east = mount(helper, TANK.east(2), Direction.EAST);
        helper.runAfterDelay(25, () -> {
            FluidTankBlockEntity tank = helper.getBlockEntity(TANK);
            helper.assertTrue(tank.getTotalTankSize() == 4 && tank.boiler.isActive()
                            && tank.boiler.getTheoreticalHeatLevel() == 1,
                    "Expected a heated four-tank boiler with whistle");
            helper.assertTrue(north.getAllocatedSu() + east.getAllocatedSu() == 0
                            && north.getExhaustAmount() + east.getExhaustAmount() == 0,
                    "A heated but dry boiler supplied power or exhaust");
            supplyWater(helper);
        });
        helper.runAfterDelay(42, () -> {
            double oneLevel = Math.min(ModConfig.effectiveTurbineMaxSu(), ModConfig.effectiveTurbineBaseSu() * 1.25);
            helper.assertTrue(Math.abs(north.getAllocatedSu() + east.getAllocatedSu() - oneLevel) < 0.01,
                    "Mounted turbines must share one available heat level, got "
                            + north.getAllocatedSu() + " + " + east.getAllocatedSu());
            helper.assertTrue(north.isBoilerMounted() != east.isBoilerMounted(),
                    "One level can sustain only one mounted turbine");
            supplyWater(helper);
            helper.setBlock(TANK.east().above(), AllBlocks.STEAM_ENGINE.get().defaultBlockState());
        });
        helper.runAfterDelay(60, () -> {
            FluidTankBlockEntity tank = helper.getBlockEntity(TANK);
            helper.assertTrue(tank.boiler.attachedEngines == 1 && tank.boiler.getMaxHeatLevelForWaterSupply() > 0,
                    "Expected one Create engine and a sustained water supply");
            helper.assertTrue(north.getAllocatedSu() + east.getAllocatedSu() == 0,
                    "Turbines reused heat already committed to a Create Steam Engine");
            north.getFluidHandler(Direction.WEST).fill(new FluidStack((Fluid) ModFluids.STEAM.getSource(), 100), FluidAction.EXECUTE);
            helper.assertTrue(!north.isBoilerMounted() && north.getAllocatedSu() > 0,
                    "No spare boiler heat should still allow pipe-fed steam");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void migrateOnlyLegacyExhaust(GameTestHelper helper) {
        var turbine = mount(helper, TANK, Direction.NORTH);
        var port = turbine.getFluidHandler(Direction.WEST);
        var registries = helper.getLevel().registryAccess();
        var live = new FluidStack((Fluid) ModFluids.STEAM.getSource(), 120);
        port.fill(live, FluidAction.EXECUTE);
        var legacy = turbine.saveWithFullMetadata(registries);
        var exhaust = new CompoundTag();
        exhaust.put("Fluid", live.save(registries));
        legacy.put("ExhaustTank", exhaust);
        turbine.loadWithComponents(legacy, registries);
        turbine.loadWithComponents(turbine.saveWithFullMetadata(registries), registries);
        helper.assertTrue(port.getFluidInTank(0).getFluid() == ModFluids.STEAM.getSource()
                        && turbine.getSteamAmount() == 120,
                "Migrating exhaust affected live steam");
        var spent = port.drain(120, FluidAction.SIMULATE);
        helper.assertTrue(spent.getFluid() == ModFluids.SPENT_STEAM.getSource() && spent.getAmount() == 120,
                "Legacy exhaust must survive reload as spent steam");
        helper.assertTrue(port.drain(live, FluidAction.EXECUTE).isEmpty()
                        && port.fill(spent, FluidAction.SIMULATE) == 0 && turbine.getExhaustAmount() == 120,
                "Simulated drain or live-steam request modified spent steam");
        helper.assertTrue(port.drain(120, FluidAction.EXECUTE).getFluid() == ModFluids.SPENT_STEAM.getSource(),
                "Spent steam could not be drained");
        var fresh = mount(helper, TANK.east(), Direction.NORTH).getFluidHandler(Direction.WEST);
        helper.assertTrue(!fresh.isFluidValid(0, spent) && fresh.fill(spent, FluidAction.EXECUTE) == 0,
                "An empty turbine accepted spent steam");
        helper.succeed();
    }
}
