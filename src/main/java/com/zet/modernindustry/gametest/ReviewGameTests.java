package com.zet.modernindustry.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.machine.IndustrialMachineBlock;
import com.zet.modernindustry.machine.hydraulicpress.HydraulicPressBlockEntity;
import com.zet.modernindustry.machine.recipe.AbstractIndustrialRecipe;
import com.zet.modernindustry.power.FuelEngineBlockEntity;
import com.zet.modernindustry.power.IndustrialTurbineBlock;
import com.zet.modernindustry.power.IndustrialTurbineBlockEntity;
import com.zet.modernindustry.power.ReactionVatBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public class ReviewGameTests {
    private static final BlockPos P = new BlockPos(2, 2, 2);

    private static IndustrialTurbineBlockEntity turbine(GameTestHelper h) {
        h.setBlock(P, ModBlocks.INDUSTRIAL_TURBINE.get().defaultBlockState()
                .setValue(IndustrialTurbineBlock.FACING, Direction.NORTH));
        return h.getBlockEntity(P);
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void exhaustMustNotRefuel(GameTestHelper h) {
        var t = turbine(h);
        var input = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(P), Direction.EAST);
        var output = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(P), Direction.WEST);
        h.assertTrue(input.fill(ReactionVatBlockEntity.steamStack(100), EXECUTE) == 100, "Missing steam intake");
        h.runAfterDelay(40, () -> {
            FluidStack spent = output.drain(1000, EXECUTE);
            h.assertTrue(spent.getAmount() > 0, "Missing exhaust");
            h.assertTrue(spent.getFluid() == ModFluids.SPENT_STEAM.getSource()
                    && spent.getFluid().defaultFluidState().is(ModTags.GASES)
                    && !spent.getFluid().defaultFluidState().is(ModTags.TURBINE_FUELS),
                    "Exhaust must be a non-fuel gas");
            h.assertTrue(input.fill(spent, SIMULATE) == 0, "Exhaust should fail simulated intake");
            int refill = input.fill(spent, EXECUTE);
            h.assertTrue(refill == 0, "Exhaust refuelled " + refill + " mB, tank now " + t.getSteamAmount()
                    + " of original 100 mB, " + t.getAllocatedSu() + " SU, bonus " + t.hasClosedLoopBonus());
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void coldTankWithWhistle(GameTestHelper h) {
        BlockPos tank = P.south();
        h.setBlock(tank, AllBlocks.FLUID_TANK.get().defaultBlockState());
        h.setBlock(tank.above(), AllBlocks.STEAM_WHISTLE.get().defaultBlockState());
        var t = turbine(h);
        h.runAfterDelay(40, () -> {
            FluidTankBlockEntity b = h.getBlockEntity(tank);
            h.assertTrue(b.boiler.isActive(), "Whistle not attached");
            h.assertTrue(t.getAllocatedSu() == 0 && t.getGeneratedSpeed() == 0 && t.getExhaustAmount() == 0, "Cold tank with whistle, heat " + b.boiler.getTheoreticalHeatLevel()
                    + ", water limit " + b.boiler.getMaxHeatLevelForWaterSupply() + ", turbine "
                    + t.getAllocatedSu() + " SU, " + t.getExhaustAmount() + " mB exhaust");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void dissimilarVatsKeepInputs(GameTestHelper h) {
        BlockPos west = P.west(), east = P.east();
        var vat = ModBlocks.REACTION_VAT.get().defaultBlockState();
        h.setBlock(west, vat);
        h.setBlock(east, vat);
        ReactionVatBlockEntity a = h.getBlockEntity(west);
        ReactionVatBlockEntity b = h.getBlockEntity(east);
        a.getFluidHandler().fill(ReactionVatBlockEntity.steamStack(1000), EXECUTE);
        b.getFluidHandler().fill(ReactionVatBlockEntity.volatileStack(1500), EXECUTE);
        h.assertTrue(a.getInputAmount() + b.getInputAmount() == 2500, "Setup failed");
        h.setBlock(P, vat);
        h.runAfterDelay(3, () -> {
            int sum = 0;
            for (var pos : new BlockPos[] {west, P, east}) {
                ReactionVatBlockEntity member = h.getBlockEntity(pos);
                if (member.isController()) sum += member.getInputAmount();
            }
            h.assertTrue(sum == 2500, "Vat bridge retained " + sum + " of 2500 mB");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void hydrogenBudget(GameTestHelper h) {
        checkBudget(h, "water_electrolysis");
        checkBudget(h, "brine_electrolysis");
        h.succeed();
    }

    private static void checkBudget(GameTestHelper h, String id) {
        var recipe = (AbstractIndustrialRecipe) h.getLevel().getRecipeManager()
                .byKey(ModernIndustry.asResource("electrolyzer/" + id)).orElseThrow().value();
        int mb = recipe.getFluidResults().stream().filter(f -> f.getFluid() == ModFluids.HYDROGEN.getSource())
                .mapToInt(FluidStack::getAmount).sum();
        double cost = 16 * ModConfig.effectiveStressImpact(ModConfig.ELECTROLYZER_STRESS_IMPACT, 2048)
                * Math.ceil(recipe.getWorkRequired() / ModConfig.effectiveSpeedMultiplier(ModConfig.ELECTROLYZER_SPEED_MULTIPLIER.get()));
        double generated = Math.ceil((double) mb / ModConfig.engineHydrogenDrain())
                * ModConfig.effectiveFuelEngineHydrogenSu();
        h.assertTrue(mb > 0 && generated < cost, id + " " + mb + " mB H2 returns " + generated + " for " + cost + " SU-ticks");
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void hydrogenRequiresFullDose(GameTestHelper h) {
        h.setBlock(P, ModBlocks.FUEL_ENGINE.get().defaultBlockState());
        FuelEngineBlockEntity engine = h.getBlockEntity(P);
        int dose = ModConfig.engineHydrogenDrain();
        var hydrogen = ModFluids.HYDROGEN.getSource();
        h.assertTrue(dose >= 7 && ModConfig.FUEL_BURNER_HYDROGEN_DRAIN_PER_TICK.get() == 2,
                "The old engine drain must migrate independently of the burner");
        engine.getTank().fill(new FluidStack(hydrogen, dose - 1), EXECUTE);
        engine.refreshPowerState();
        h.assertTrue(engine.getGeneratedSpeed() == 0, "A partial dose generated power");
        h.runAfterDelay(3, () -> {
            h.assertTrue(engine.getStoredFluid().getAmount() == dose - 1 && engine.calculateAddedStressCapacity() == 0,
                    "Partial dose must wait for more gas");
            engine.getTank().fill(new FluidStack(hydrogen, dose + 1), EXECUTE);
            engine.refreshPowerState();
            h.assertTrue(engine.getGeneratedSpeed() > 0, "Full doses must restart the engine");
        });
        h.runAfterDelay(7, () -> {
            h.assertTrue(engine.getStoredFluid().isEmpty() && engine.getGeneratedSpeed() == 0,
                    "Engine did not consume both full doses and stop");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100, batch = "configToggle")
    public static void spentSteamCondensesWithoutSyntheticFuel(GameTestHelper h) {
        BlockPos vatPos = P.west();
        h.setBlock(vatPos, ModBlocks.REACTION_VAT.get().defaultBlockState());
        h.setBlock(P, Blocks.SNOW_BLOCK.defaultBlockState());
        h.setBlock(P.east(), AllBlocks.ENCASED_FAN.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST));
        h.setBlock(P.east(2), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST));
        ReactionVatBlockEntity vat = h.getBlockEntity(vatPos);
        var exhaust = new FluidStack((Fluid) ModFluids.SPENT_STEAM.getSource(), 1000);
        h.assertTrue(vat.getFluidHandler().fill(exhaust, EXECUTE) == 1000, "Vat rejected exhaust");
        var toggle = ModConfig.RECIPE_REACTION_VAT_SYNTHETIC_FUEL_COOLING;
        boolean old = toggle.get();
        toggle.set(false);
        h.runAfterDelay(45, () -> {
            try {
                h.assertTrue(!ModConfig.isRecipeEnabled(ModernIndustry.asResource("vat_cooling/synthetic_fuel")),
                        "The synthetic fuel switch did not disable its own recipe");
                h.assertTrue(vat.getOutputFluid().getFluid() == Fluids.WATER && vat.getOutputAmount() > 0
                        && vat.getInputAmount() + vat.getOutputAmount() == 1000,
                        "Spent steam should still condense to water at 1:1");
            } finally {
                toggle.set(old);
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 220)
    public static void adjacentInputOnlyTank(GameTestHelper h) {
        BlockPos press = P.above(2);
        var state = ModBlocks.HYDRAULIC_PRESS.get().defaultBlockState()
                .setValue(IndustrialMachineBlock.FACING, Direction.NORTH)
                .setValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS, Direction.Axis.X);
        h.setBlock(P, AllBlocks.BASIN.get().defaultBlockState());
        h.setBlock(press, state);
        h.setBlock(press.east(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST));
        h.setBlock(press.south(), state);
        HydraulicPressBlockEntity other = h.getBlockEntity(press.south());
        BasinBlockEntity basin = h.getBlockEntity(P);
        h.assertTrue(other.getFluidHandler().fill(new FluidStack(Fluids.WATER, 500), EXECUTE) == 500, "Missing water");
        basin.getInputInventory().insertItem(0, new ItemStack(AllItems.IRON_SHEET.get(), 2), false);
        h.runAfterDelay(160, () -> {
            int count = basin.getInputInventory().getStackInSlot(0).getCount();
            int output = basin.getOutputInventory().getStackInSlot(0).getCount();
            h.assertTrue(count == 2 && output == 0 && other.getInputTank(0).getFluidAmount() == 500, "Adjacent input-only press left " + count
                    + " plates, " + output + " outputs, water " + other.getInputTank(0).getFluidAmount());
            h.succeed();
        });
    }
}
