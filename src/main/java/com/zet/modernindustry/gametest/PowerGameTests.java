package com.zet.modernindustry.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.FuelBurnerBlock;
import com.zet.modernindustry.power.FuelBurnerBlock.BurnerHeat;
import com.zet.modernindustry.power.FuelBurnerBlockEntity;
import com.zet.modernindustry.power.FuelEngineBlock;
import com.zet.modernindustry.power.FuelEngineBlockEntity;
import com.zet.modernindustry.power.FuelEngineBlockEntity.FuelMode;
import com.zet.modernindustry.power.IndustrialTurbineBlock;
import com.zet.modernindustry.power.IndustrialTurbineBlockEntity;
import com.zet.modernindustry.power.IndustrialTurbineBlockEntity.Status;
import com.zet.modernindustry.power.ReactionVatBlock;
import com.zet.modernindustry.power.ReactionVatBlockEntity;
import com.zet.modernindustry.power.ReactionVatBlockEntity.CoolingTier;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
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
public class PowerGameTests {

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void volatileElectrolyteRecipeLoaded(GameTestHelper helper) {
        ResourceLocation id = ModernIndustry.asResource("volatile_electrolyte");
        RecipeHolder<?> holder = helper.getLevel().getRecipeManager().byKey(id).orElse(null);
        helper.assertTrue(holder != null, "Expected volatile_electrolyte heated mixing recipe to load");
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(ModernIndustry.asResource("steam")).isPresent(),
                "Expected steam heated mixing recipe to load");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void reactionVatConnectsSharesAndSplitsTank(GameTestHelper helper) {
        BlockPos p1 = new BlockPos(1, 1, 1);
        BlockPos p2 = new BlockPos(2, 1, 1);
        BlockPos p3 = new BlockPos(1, 1, 2);
        BlockPos p4 = new BlockPos(2, 1, 2);

        helper.setBlock(p1, ModBlocks.REACTION_VAT.get().defaultBlockState());
        helper.setBlock(p2, ModBlocks.REACTION_VAT.get().defaultBlockState());
        helper.setBlock(p3, ModBlocks.REACTION_VAT.get().defaultBlockState());
        helper.setBlock(p4, ModBlocks.REACTION_VAT.get().defaultBlockState());

        helper.runAfterDelay(2, () -> {
            BlockState s1 = helper.getBlockState(p1);
            helper.assertTrue(!s1.getValue(ReactionVatBlock.EAST), "Expected shared east wall open on (1,1,1)");
            helper.assertTrue(!s1.getValue(ReactionVatBlock.SOUTH), "Expected shared south wall open on (1,1,1)");
            helper.assertTrue(s1.getValue(ReactionVatBlock.NORTH), "Expected exterior north wall closed on (1,1,1)");
            helper.assertTrue(s1.getValue(ReactionVatBlock.WEST), "Expected exterior west wall closed on (1,1,1)");

            ReactionVatBlockEntity v1 = helper.getBlockEntity(p1);
            ReactionVatBlockEntity v4 = helper.getBlockEntity(p4);
            helper.assertTrue(v1 != null && v4 != null, "Expected ReactionVatBlockEntities");
            helper.assertTrue(v1.getControllerBE().getPoolSize() == 4, "Expected pool size 4");
            helper.assertTrue(v1.getControllerBE().getPoolCapacityPerTank() == 16000, "Expected 16000 mB capacity");

            IFluidHandler cap = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
                    helper.absolutePos(p4), Direction.UP);
            helper.assertTrue(cap != null, "Expected fluid capability on non-controller vat block");
            int filled = cap.fill(ReactionVatBlockEntity.syntheticStack(4000), FluidAction.EXECUTE);
            helper.assertTrue(filled == 4000, "Expected to fill 4000 mB Synthetic Fuel, got " + filled);
            helper.assertTrue(v1.getSyntheticAmount() == 4000, "Expected controller to hold 4000 mB");

            // Break one corner and verify zero fluid lost.
            helper.setBlock(p4, Blocks.AIR.defaultBlockState());
            helper.runAfterDelay(2, () -> {
                ReactionVatBlockEntity c = helper.getBlockEntity(p1);
                helper.assertTrue(c != null && c.getControllerBE().getPoolSize() == 3, "Expected pool size 3 after break");
                helper.assertTrue(c.getSyntheticAmount() == 4000,
                        "Expected 4000 mB preserved after removing corner, got " + c.getSyntheticAmount());
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 120)
    public static void reactionVatCoolsVolatileAndSteam(GameTestHelper helper) {
        BlockPos vatPos = new BlockPos(1, 2, 2);
        BlockPos snowPos = new BlockPos(2, 2, 2);
        BlockPos fanPos = new BlockPos(3, 2, 2);
        BlockPos motorPos = new BlockPos(4, 2, 2);

        helper.setBlock(vatPos, ModBlocks.REACTION_VAT.get().defaultBlockState());
        helper.setBlock(snowPos, Blocks.SNOW_BLOCK.defaultBlockState());
        helper.setBlock(fanPos, AllBlocks.ENCASED_FAN.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST));
        helper.setBlock(motorPos, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST));

        ReactionVatBlockEntity vat = helper.getBlockEntity(vatPos);
        helper.assertTrue(vat != null, "Expected ReactionVatBlockEntity");
        vat.getFluidHandler().fill(ReactionVatBlockEntity.volatileStack(1000), FluidAction.EXECUTE);

        helper.runAfterDelay(45, () -> {
            helper.assertTrue(vat.getCoolingTier() == CoolingTier.CHILLED,
                    "Expected CHILLED cooling tier with Snow Block, got " + vat.getCoolingTier());
            helper.assertTrue(vat.getSyntheticAmount() > 0,
                    "Expected Synthetic Fuel condensed by snow-chilled fan, got 0");
            helper.assertTrue(vat.getInputAmount() + vat.getOutputAmount() == 1000,
                    "Expected 1:1 mass conservation during Volatile condensation");

            // Now clear and test Steam -> Water condensation in the same open pool.
            vat.getFluidHandler().drain(4000, FluidAction.EXECUTE);
            vat.getFluidHandler().drain(4000, FluidAction.EXECUTE);
            vat.getFluidHandler().fill(ReactionVatBlockEntity.steamStack(1000), FluidAction.EXECUTE);
            helper.runAfterDelay(45, () -> {
                FluidStack condensed = vat.getOutputFluid();
                helper.assertTrue(condensed.getFluid() == Fluids.WATER && condensed.getAmount() > 0,
                        "Expected Steam to condense into Water, got " + condensed);
                helper.assertTrue(vat.getInputAmount() + vat.getOutputAmount() == 1000,
                        "Expected 1:1 mass conservation during Steam condensation");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void fuelBurnerRegistersBoilerHeaterAndScales(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        BlockPos absPos = helper.absolutePos(pos);
        helper.setBlock(pos, ModBlocks.FUEL_BURNER.get().defaultBlockState());
        FuelBurnerBlockEntity burner = helper.getBlockEntity(pos);
        helper.assertTrue(burner != null, "Expected FuelBurnerBlockEntity");

        // Empty -> NONE / BoilerHeater.NO_HEAT (-1) / comparator 0
        helper.assertTrue(burner.getCurrentHeat() == BurnerHeat.NONE, "Expected NONE when empty");
        helper.assertTrue(BoilerHeater.findHeat(helper.getLevel(), absPos, helper.getBlockState(pos)) == BoilerHeater.NO_HEAT,
                "Expected NO_HEAT from BoilerHeater registry when empty");
        helper.assertTrue(helper.getBlockState(pos).getAnalogOutputSignal(helper.getLevel(), absPos) == 0,
                "Expected comparator 0 when empty");

        // Hydrogen gas buffer -> PASSIVE (0)
        Fluid h2 = ModFluids.HYDROGEN.getSource();
        burner.getFluidHandler().fill(new FluidStack(h2, 500), FluidAction.EXECUTE);
        helper.assertTrue(burner.getCurrentHeat() == BurnerHeat.PASSIVE, "Expected PASSIVE on Hydrogen");
        helper.assertTrue(BoilerHeater.findHeat(helper.getLevel(), absPos, helper.getBlockState(pos)) == BoilerHeater.PASSIVE_HEAT,
                "Expected PASSIVE_HEAT from BoilerHeater registry on Hydrogen");
        helper.assertTrue(helper.getBlockState(pos).getAnalogOutputSignal(helper.getLevel(), absPos) > 0,
                "Expected non-zero comparator on PASSIVE fuel");

        // Drain gas, fill Synthetic Fuel -> KINDLED (1)
        burner.getFluidHandler().drain(1000, FluidAction.EXECUTE);
        Fluid syn = ModFluids.SYNTHETIC_FUEL.getSource();
        burner.getFluidHandler().fill(new FluidStack(syn, 1000), FluidAction.EXECUTE);
        helper.assertTrue(burner.getCurrentHeat() == BurnerHeat.KINDLED, "Expected KINDLED on Synthetic Fuel");
        helper.assertTrue(BoilerHeater.findHeat(helper.getLevel(), absPos, helper.getBlockState(pos)) == 1.0f,
                "Expected heat 1.0 from BoilerHeater registry on Synthetic Fuel");
        helper.assertTrue(helper.getBlockState(pos).getAnalogOutputSignal(helper.getLevel(), absPos) == 15,
                "Expected comparator 15 at full 1000 mB fuel");

        // Add Oxygen gas boost -> SEETHING (2)
        Fluid o2 = ModFluids.OXYGEN.getSource();
        int o2Filled = burner.getFluidHandler().fill(new FluidStack(o2, 500), FluidAction.EXECUTE);
        helper.assertTrue(o2Filled == 500, "Expected Oxygen boost tank to accept 500 mB");
        helper.assertTrue(burner.getCurrentHeat() == BurnerHeat.SEETHING, "Expected SEETHING with Oxygen boost");
        helper.assertTrue(BoilerHeater.findHeat(helper.getLevel(), absPos, helper.getBlockState(pos)) == 2.0f,
                "Expected heat 2.0 from BoilerHeater registry with Oxygen boost");

        // NBT round-trip check
        var reg = helper.getLevel().registryAccess();
        CompoundTag saved = burner.saveWithFullMetadata(reg);
        // A pre-upgrade world can have saved fuel and heat but no native blaze state.
        helper.setBlock(pos, ModBlocks.FUEL_BURNER.get().defaultBlockState());
        burner.loadWithComponents(saved, reg);
        burner.refreshHeatState();
        helper.assertTrue(BasinBlockEntity.getHeatLevelOf(helper.getBlockState(pos)) == HeatLevel.SEETHING,
                "Restored burner must superheat a Basin even if the old block state lacks heat");
        helper.assertTrue(burner.getCurrentHeat() == BurnerHeat.SEETHING
                        && burner.getFuelAmount() == 1000
                        && burner.getOxygenAmount() == 500,
                "Expected FuelBurner state preserved across NBT round-trip");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void industrialTurbineSteamAndClosedLoop(GameTestHelper helper) {
        BlockPos turbPos = new BlockPos(2, 1, 2);
        helper.setBlock(turbPos, ModBlocks.INDUSTRIAL_TURBINE.get().defaultBlockState()
                .setValue(IndustrialTurbineBlock.FACING, Direction.NORTH));
        IndustrialTurbineBlockEntity turb = helper.getBlockEntity(turbPos);
        helper.assertTrue(turb != null, "Expected IndustrialTurbineBlockEntity");

        // Shaft side must reject fluid capability; side/top must accept.
        helper.assertTrue(helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
                helper.absolutePos(turbPos), Direction.NORTH) == null, "Output shaft face should reject fluid cap");
        helper.assertTrue(helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
                helper.absolutePos(turbPos), Direction.UP) != null, "Top face should expose fluid cap");

        // Dry -> NO_STEAM, 0 RPM, 0 SU
        turb.refreshPower();
        helper.assertTrue(turb.getStatus() == Status.NO_STEAM, "Expected NO_STEAM when empty");
        helper.assertTrue(turb.getGeneratedSpeed() == 0 && turb.calculateAddedStressCapacity() == 0,
                "Expected dry turbine to stop");

        // Pipe-fed Steam -> RUNNING @ 32 RPM with +25% closed-loop bonus while exhaust < 75%
        Fluid steam = ModFluids.STEAM.getSource();
        int filled = turb.getFluidHandler(Direction.UP).fill(new FluidStack(steam, 1500), FluidAction.EXECUTE);
        helper.assertTrue(filled == 1500, "Expected turbine to accept 1500 mB Steam");
        helper.assertTrue(turb.getStatus() == Status.RUNNING, "Expected RUNNING with Steam");
        helper.assertTrue(turb.getGeneratedSpeed() == 32, "Expected 32 RPM on pipe-fed Steam, got " + turb.getGeneratedSpeed());
        helper.assertTrue(turb.hasClosedLoopBonus(), "Expected +25% closed-loop bonus with empty exhaust");
        float bonusSu = turb.getAllocatedSu();
        float expectedOpenSu = (float) Math.min(ModConfig.effectiveTurbineMaxSu(), ModConfig.effectiveTurbineBaseSu() * 2.0);
        helper.assertTrue(Math.abs(bonusSu - Math.min((float) ModConfig.effectiveTurbineMaxSu(), expectedOpenSu * 1.25f)) < 1.0f,
                "Expected +25% closed-loop SU, got " + bonusSu);

        // Fill exhaust tank >= 75% directly via NBT -> closed-loop bonus drops
        var reg = helper.getLevel().registryAccess();
        CompoundTag tag = turb.saveWithFullMetadata(reg);
        CompoundTag exTag = new CompoundTag();
        exTag.put("Fluid", new FluidStack(steam, 900).save(reg));
        tag.put("ExhaustTank", exTag);
        turb.loadWithComponents(tag, reg);
        turb.refreshPower();
        helper.assertTrue(!turb.hasClosedLoopBonus(), "Expected closed-loop bonus dropped when exhaust >= 75% full");
        helper.assertTrue(Math.abs(turb.getAllocatedSu() - expectedOpenSu) < 1.0f,
                "Expected base open-loop SU without bonus, got " + turb.getAllocatedSu());

        // Drain exhaust -> closed-loop bonus returns
        FluidStack drained = turb.getFluidHandler(Direction.UP).drain(500, FluidAction.EXECUTE);
        helper.assertTrue(drained.getAmount() == 500 && drained.getFluid() == ModFluids.SPENT_STEAM.getSource(),
                "Legacy exhaust must migrate to spent steam");
        helper.assertTrue(turb.getFluidHandler(Direction.UP).fill(drained, FluidAction.EXECUTE) == 0,
                "Migrated exhaust must never restart the turbine");
        helper.assertTrue(turb.hasClosedLoopBonus(), "Expected closed-loop bonus restored after draining exhaust");

        // NBT round-trip check
        CompoundTag saved = turb.saveWithFullMetadata(reg);
        turb.loadWithComponents(saved, reg);
        helper.assertTrue(turb.getSteamAmount() == 1500 && turb.getExhaustAmount() == 400,
                "Expected steam and exhaust buffers preserved on NBT round-trip");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void fuelEngineSyntheticAndHydrogen(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, ModBlocks.FUEL_ENGINE.get().defaultBlockState()
                .setValue(FuelEngineBlock.FACING, Direction.NORTH));
        FuelEngineBlockEntity engine = helper.getBlockEntity(pos);
        helper.assertTrue(engine != null, "Expected FuelEngineBlockEntity");

        // Shaft side must reject fluid capability; side/top must accept.
        helper.assertTrue(helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
                helper.absolutePos(pos), Direction.NORTH) == null, "Output shaft face should reject fluid cap");
        helper.assertTrue(helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
                helper.absolutePos(pos), Direction.UP) != null, "Top face should expose fluid cap");

        // Empty -> 0 RPM
        helper.assertTrue(engine.getGeneratedSpeed() == 0, "Expected 0 RPM when empty");

        // Synthetic Fuel -> 1024 SU @ 32 RPM, burns 1 mB / 4 ticks
        Fluid syn = ModFluids.SYNTHETIC_FUEL.getSource();
        engine.getTank().fill(new FluidStack(syn, 100), FluidAction.EXECUTE);
        engine.refreshPowerState();
        helper.assertTrue(engine.getFuelMode() == FuelMode.SYNTHETIC, "Expected SYNTHETIC mode");
        helper.assertTrue(engine.getGeneratedSpeed() == 32, "Expected 32 RPM");
        helper.assertTrue(Math.abs(engine.calculateAddedStressCapacity() * 32.0f - 1024.0f) < 1.0f,
                "Expected 1024 SU on Synthetic Fuel");

        helper.runAfterDelay(20, () -> {
            int remainingSyn = engine.getStoredFluid().getAmount();
            helper.assertTrue(remainingSyn < 100 && remainingSyn >= 90,
                    "Expected ~95 mB Synthetic Fuel after 20 ticks, got " + remainingSyn);

            // Switch to Hydrogen emergency buffer -> 256 SU @ 16 RPM
            engine.getTank().drain(1000, FluidAction.EXECUTE);
            Fluid h2 = ModFluids.HYDROGEN.getSource();
            engine.getTank().fill(new FluidStack(h2, 100), FluidAction.EXECUTE);
            engine.refreshPowerState();
            helper.assertTrue(engine.getFuelMode() == FuelMode.HYDROGEN, "Expected HYDROGEN mode");
            helper.assertTrue(engine.getGeneratedSpeed() == 16, "Expected 16 RPM on Hydrogen");
            helper.assertTrue(Math.abs(engine.calculateAddedStressCapacity() * 16.0f - 256.0f) < 1.0f,
                    "Expected 256 SU on Hydrogen");

            // Check no-perpetual-motion invariant for Hydrogen:
            double h2SuTicksPer500 = (500.0 / ModConfig.FUEL_ENGINE_HYDROGEN_DRAIN_PER_TICK.get())
                    * ModConfig.effectiveFuelEngineHydrogenSu();
            helper.assertTrue(h2SuTicksPer500 < 512.0 * 160.0,
                    "Hydrogen buffer must not create a perpetual-motion SU loop! got " + h2SuTicksPer500);

            var reg = helper.getLevel().registryAccess();
            CompoundTag saved = engine.saveWithFullMetadata(reg);
            engine.loadWithComponents(saved, reg);
            helper.assertTrue(engine.getFuelMode() == FuelMode.HYDROGEN, "Expected mode preserved on load");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void powerConfigClampsBadValues(GameTestHelper helper) {
        helper.assertTrue(ModConfig.clampGeneratorSu(-5, 16384) == 0.0, "Negative SU must clamp to 0");
        helper.assertTrue(ModConfig.clampGeneratorSu(Double.NaN, 16384) == 0.0, "NaN SU must clamp to 0");
        helper.assertTrue(ModConfig.clampGeneratorSu(999999, 16384) == 16384.0, "Over-max SU must clamp");
        helper.assertTrue(ModConfig.clampCondenseRate(-1) == 0.0, "Negative condense rate must clamp to 0");
        helper.assertTrue(ModConfig.clampRpm(0) == 1 && ModConfig.clampRpm(999) == 256, "RPM clamp bounds");
        helper.assertTrue(ModConfig.clampMaxPoolBlocks(0) == 1 && ModConfig.clampMaxPoolBlocks(999) == 64,
                "Max pool clamp bounds");
        helper.succeed();
    }
}
