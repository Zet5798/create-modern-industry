package com.zet.modernindustry.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.crafter.MechanicalCraftingRecipe;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.compat.display.ModDisplaySources;
import com.zet.modernindustry.power.FuelBurnerBlockEntity;
import com.zet.modernindustry.power.FuelCanisterItem;
import com.zet.modernindustry.power.FuelEngineBlockEntity;
import com.zet.modernindustry.power.IndustrialTurbineBlockEntity;
import com.zet.modernindustry.power.ReactionVatBlockEntity;
import com.zet.modernindustry.power.pacer.GasScrubberBlockEntity;
import com.zet.modernindustry.power.pacer.HeatExchangerBlock;
import com.zet.modernindustry.power.pacer.HeatExchangerBlockEntity;
import com.zet.modernindustry.power.pacer.MegaTurbineBlock;
import com.zet.modernindustry.power.pacer.MegaTurbineBlockEntity;
import com.zet.modernindustry.power.pacer.MegaTurbineShaftBlock;
import com.zet.modernindustry.power.pacer.MegaTurbineShaftBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.PacerBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public class PacerPowerLoopGameTests {
    private static final BlockPos HX = new BlockPos(2, 2, 2);
    private static final BlockPos HEAD = new BlockPos(10, 4, 6);
    private static final BlockPos VAT = new BlockPos(6, 3, 15);

    private static IFluidHandler port(GameTestHelper h, BlockPos p, Direction side) {
        var port = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(p), side);
        h.assertTrue(port != null, "Missing " + side + " connection at " + p);
        return port;
    }

    private static void route(GameTestHelper h, IFluidHandler source, IFluidHandler target, int amount) {
        FluidStack fluid = source.drain(amount, FluidAction.SIMULATE);
        h.assertTrue(fluid.getAmount() == amount && target.fill(fluid, FluidAction.SIMULATE) == amount,
                "Cannot transfer " + amount + " mB, source supplied " + fluid);
        h.assertTrue(target.fill(source.drain(fluid, FluidAction.EXECUTE), FluidAction.EXECUTE) == amount,
                "Actual transfer differed from simulation");
    }

    private static void seedTank(GameTestHelper h, BlockPos pos, String key, Fluid fluid, int amount) {
        var reg = h.getLevel().registryAccess();
        var be = h.getLevel().getBlockEntity(h.absolutePos(pos));
        var nbt = be.saveWithFullMetadata(reg);
        var tank = new CompoundTag();
        tank.put("Fluid", new FluidStack(fluid, amount).save(reg));
        nbt.put(key, tank);
        be.loadWithComponents(nbt, reg);
    }

    private static HeatExchangerBlockEntity exchanger(GameTestHelper h, int hot) {
        h.setBlock(HX, PacerBlocks.HEAT_EXCHANGER.get().defaultBlockState()
                .setValue(HeatExchangerBlock.FACING, Direction.NORTH));
        // Switch fixture explicitly to legacy STEAM mode (400 mB water -> 400 mB ordinary steam per 100 salt).
        HeatExchangerBlockEntity be = h.getBlockEntity(HX);
        var reg = h.getLevel().registryAccess();
        var nbt = be.saveWithFullMetadata(reg);
        nbt.putString("OutputMode", "STEAM");
        be.loadWithComponents(nbt, reg);
        var salt = new FluidStack((Fluid) ModFluids.SUPERHEATED_MOLTEN_SALT.getSource(), hot);
        var water = new FluidStack(Fluids.WATER, hot * 4);
        var hotPort = port(h, HX, Direction.SOUTH);
        var waterPort = port(h, HX, Direction.EAST);
        h.assertTrue(waterPort.fill(salt, FluidAction.EXECUTE) == 0 && hotPort.fill(water, FluidAction.EXECUTE) == 0
                        && port(h, HX, Direction.UP).fill(salt, FluidAction.EXECUTE) == 0
                        && port(h, HX, Direction.DOWN).fill(water, FluidAction.EXECUTE) == 0,
                "Exchanger crossed the water or salt circuit");
        h.assertTrue(hotPort.fill(salt, FluidAction.EXECUTE) == hot
                        && waterPort.fill(water, FluidAction.EXECUTE) == hot * 4
                        && hotPort.drain(hot, FluidAction.EXECUTE).isEmpty()
                        && port(h, HX, Direction.WEST).drain(hot, FluidAction.EXECUTE).isEmpty(),
                "Inputs must be fill-only");
        return h.getBlockEntity(HX);
    }

    @GameTest(template = "empty", timeoutTicks = 130)
    public static void reserveBothExchangerOutputs(GameTestHelper h) {
        var hx = exchanger(h, 300);
        seedTank(h, HX, "Cold", ModFluids.MOLTEN_SALT.getSource(), 15901);
        h.runAfterDelay(25, () -> {
            h.assertTrue(hx.getHotAmount() == 300 && hx.getWaterAmount() == 1200
                            && hx.getColdAmount() == 15901 && hx.getSteamAmount() == 0,
                    "Partial room on the salt return consumed a charge");
            port(h, HX, Direction.DOWN).drain(1, FluidAction.EXECUTE);
            seedTank(h, HX, "Steam", ModFluids.STEAM.getSource(), 15601);
        });
        h.runAfterDelay(50, () -> {
            h.assertTrue(hx.getHotAmount() == 300 && hx.getWaterAmount() == 1200
                            && hx.getColdAmount() == 15900 && hx.getSteamAmount() == 15601,
                    "Partial room on the steam outlet consumed salt or water");
            port(h, HX, Direction.NORTH).drain(1, FluidAction.EXECUTE);
        });
        h.runAfterDelay(95, () -> {
            h.assertTrue(hx.getHotAmount() == 200 && hx.getWaterAmount() == 800
                            && hx.getColdAmount() == 16000 && hx.getSteamAmount() == 16000,
                    "Both full outputs must contain precisely one new charge");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 35)
    public static void scrubberPortsAndRecoveryStorage(GameTestHelper h) {
        h.setBlock(HX, PacerBlocks.GAS_SCRUBBER.get().defaultBlockState());
        GasScrubberBlockEntity scrubber = h.getBlockEntity(HX);
        seedTank(h, HX, "Recovered", ModFluids.VENT_GAS.getSource(), 250);
        var outlet = port(h, HX, Direction.UP);
        var heliumOutlet = port(h, HX, Direction.DOWN);
        var ventStack = new FluidStack((Fluid) ModFluids.VENT_GAS.getSource(), 10);
        h.assertTrue(heliumOutlet.fill(ventStack, FluidAction.EXECUTE) == 0
                        && heliumOutlet.drain(ventStack, FluidAction.SIMULATE).isEmpty()
                        && outlet.fill(ventStack, FluidAction.EXECUTE) == 0,
                "Recovered Vent Gas must stay isolated to UP and Helium-3 to DOWN");
        h.assertTrue(BlockStressValues.getImpact(PacerBlocks.GAS_SCRUBBER.get()) == ModConfig.pacerGasScrubberStressImpact(),
                "Scrubber stress not registered");
        h.runAfterDelay(15, () -> {
            h.assertTrue(scrubber.getRecoveryRate() == 0 && scrubber.getGasAmount() == 250
                            && outlet.drain(250, FluidAction.SIMULATE).getFluid() == ModFluids.VENT_GAS.getSource()
                            && outlet.drain(250, FluidAction.EXECUTE).getAmount() == 250 && scrubber.getGasAmount() == 0,
                    "Idle scrubber lost or fabricated gas across reload");
            h.succeed();
        });
    }

    private static MegaTurbineBlockEntity hall(GameTestHelper h) {
        // 5×5×1 outer casing frame (16 casings) around an open 3×3 interior (8 air blocks).
        for (int x = -2; x <= 2; x++)
            for (int y = -2; y <= 2; y++) {
                if (Math.abs(x) == 2 || Math.abs(y) == 2)
                    h.setBlock(HEAD.offset(x, y, 0), PacerBlocks.MEGA_TURBINE_CASING.get().defaultBlockState());
            }
        h.setBlock(HEAD, PacerBlocks.MEGA_TURBINE.get().defaultBlockState()
                .setValue(MegaTurbineBlock.FACING, Direction.NORTH));
        h.setBlock(HEAD.north(), PacerBlocks.MEGA_TURBINE_SHAFT.get().defaultBlockState()
                .setValue(MegaTurbineShaftBlock.AXIS, Direction.Axis.Z));
        h.setBlock(HEAD.north(2), AllBlocks.SHAFT.get().defaultBlockState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        h.setBlock(HEAD.north(3), AllBlocks.ENCASED_FAN.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.NORTH));
        return h.getBlockEntity(HEAD);
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 130)
    public static void megaPortLimitsAndRepair(GameTestHelper h) {
        var mega = hall(h);
        h.runAfterDelay(15, () -> {
            h.assertTrue(mega.isAssembled() && mega.getAllocatedSu() == 0, "Empty 5x5x1 frame should be assembled but stopped");
            var input = port(h, HEAD.above(2), Direction.UP);
            var output = port(h, HEAD.below(2), Direction.DOWN);
            var vent = new FluidStack((Fluid) ModFluids.VENT_GAS.getSource(), 250);
            h.assertTrue(input.fill(vent, FluidAction.EXECUTE) == 0
                            && !IndustrialTurbineBlockEntity.isSteamFuel(vent)
                            && !FuelBurnerBlockEntity.isFuelFluid(vent)
                            && !FuelEngineBlockEntity.isAcceptedFuel(vent)
                            && !FuelCanisterItem.isFuelAllowed(vent),
                    "Recovered gas must never pass a fuel valve");
            var live = ReactionVatBlockEntity.steamStack(500);
            var spent = new FluidStack((Fluid) ModFluids.SPENT_STEAM.getSource(), 500);
            h.assertTrue(input.fill(spent, FluidAction.EXECUTE) == 0 && output.fill(live, FluidAction.EXECUTE) == 0
                            && input.fill(live, FluidAction.EXECUTE) == 500 && input.drain(1, FluidAction.EXECUTE).isEmpty(),
                    "Mega turbine manifolds must isolate live and spent steam");
            seedTank(h, HEAD, "Exhaust", ModFluids.SPENT_STEAM.getSource(), MegaTurbineBlockEntity.CAPACITY - 4);
        });
        h.runAfterDelay(30, () -> {
            h.assertTrue(mega.getSteamAmount() == 496 && mega.getExhaustAmount() == MegaTurbineBlockEntity.CAPACITY
                            && mega.getAllocatedSu() == 0, "Saturated Mega turbine lost fluid or kept generating");
            var reg = h.getLevel().registryAccess();
            mega.loadWithComponents(mega.saveWithFullMetadata(reg), reg);
            // Blocking the open 3×3 rotor ring halts the turbine cleanly.
            h.setBlock(HEAD.east(), Blocks.STONE);
            port(h, HEAD.below(2), Direction.DOWN).drain(32000, FluidAction.EXECUTE);
        });
        h.runAfterDelay(50, () -> {
            h.assertTrue(!mega.isAssembled() && mega.getSteamAmount() == 496 && mega.getAllocatedSu() == 0,
                    "Obstructing the open 3x3 rotor ring allowed generation or lost steam");
            h.setBlock(HEAD.east(), Blocks.AIR);
        });
        h.runAfterDelay(75, () -> {
            h.assertTrue(mega.isAssembled() && mega.getAllocatedSu() == ModConfig.megaTurbineMaxSu(),
                    "Cleared 5x5x1 turbine did not return to full capacity");
            h.setBlock(HEAD.east(2), Blocks.AIR);
        });
        h.runAfterDelay(95, () -> {
            h.assertTrue(!mega.isAssembled() && mega.getAllocatedSu() == 0, "Missing outer casing allowed generation");
            h.setBlock(HEAD.east(2), PacerBlocks.MEGA_TURBINE_CASING.get().defaultBlockState());
            h.setBlock(HEAD.above(2), Blocks.AIR);
        });
        h.runAfterDelay(115, () -> {
            h.assertTrue(!mega.isAssembled() && mega.getAllocatedSu() == 0, "Missing manifold casing allowed generation");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 105)
    public static void liveNetworkFollowsSupply(GameTestHelper h) {
        var mega = hall(h);
        h.onEachTick(() -> {
            long tick = h.getTick();
            if (tick >= 10 && tick < 70) {
                int flow = tick < 30 ? 8 : tick < 50 ? 16 : 4;
                var inlet = port(h, HEAD.above(2), Direction.UP);
                h.assertTrue(inlet.fill(ReactionVatBlockEntity.steamStack(flow), FluidAction.EXECUTE) == flow,
                        "Live steam supply was rejected");
            }
            if (tick == 25 || tick == 45 || tick == 65) {
                int expected = tick == 25 ? 65536 : tick == 45 ? 131072 : 32768;
                MegaTurbineShaftBlockEntity hub = h.getBlockEntity(HEAD.north());
                h.assertTrue(mega.hasNetwork() && mega.getOrCreateNetwork().getActualCapacityOf(mega) == expected
                                && mega.getSpeed() == 64 && Math.abs(hub.getSpeed()) == 64,
                        "At tick " + tick + " expected " + expected + " SU and 64 RPM through Mega Turbine Shaft");
            }
            if (tick == 90) {
                h.assertTrue(mega.getExhaustAmount() == 560 && mega.getSteamAmount() == 0
                                && mega.getAllocatedSu() == 0 && mega.getGeneratedSpeed() == 0,
                        "Supply ended without a lossless shutdown");
                h.succeed();
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void megaRecipesAreCrafterOnly(GameTestHelper h) {
        var manager = h.getLevel().getRecipeManager();
        for (String name : new String[]{"mega_turbine", "mega_turbine_shaft", "mega_turbine_casing"}) {
            var id = ModernIndustry.asResource(name);
            var crafting = manager.byKey(id);
            h.assertTrue(crafting.isEmpty() || crafting.get().value().getType() != RecipeType.CRAFTING,
                    name + " must not have a vanilla Crafting Table recipe");
            var mech = manager.getAllRecipesFor(AllRecipeTypes.MECHANICAL_CRAFTING.<net.minecraft.world.item.crafting.CraftingInput, MechanicalCraftingRecipe>getType())
                    .stream().filter(r -> r.value().getResultItem(h.getLevel().registryAccess())
                            .is(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id)))
                    .findFirst();
            h.assertTrue(mech.isPresent(), name + " missing create:mechanical_crafting recipe");
        }
        h.assertTrue(BlockStressValues.getImpact(PacerBlocks.MEGA_TURBINE_SHAFT.get()) == 0.0,
                "Mega Turbine Shaft must be a zero-impact kinetic relay");
        h.succeed();
    }

    private static void fan(GameTestHelper h, Direction side) {
        var fan = VAT.relative(side, 2);
        h.setBlock(fan, AllBlocks.ENCASED_FAN.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, side.getOpposite()));
        h.setBlock(fan.relative(side), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, side.getOpposite()));
        SmartBlockEntity motor = h.getBlockEntity(fan.relative(side));
        motor.getBehaviour(ScrollValueBehaviour.TYPE).setValue(64);
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 700)
    public static void exchangerBankAndMegaReturnEveryDrop(GameTestHelper h) {
        var hx = exchanger(h, 500);
        var mega = hall(h);
        h.setBlock(VAT, ModBlocks.REACTION_VAT.get().defaultBlockState());
        ReactionVatBlockEntity vat = h.getBlockEntity(VAT);
        fan(h, Direction.WEST);
        fan(h, Direction.NORTH);
        var bank = new IndustrialTurbineBlockEntity[4];
        for (int i = 0; i < bank.length; i++) {
            BlockPos pos = HEAD.offset(4 + i, 0, 0);
            h.setBlock(pos, ModBlocks.INDUSTRIAL_TURBINE.get().defaultBlockState());
            bank[i] = h.getBlockEntity(pos);
        }
        h.runAfterDelay(115, () -> {
            h.assertTrue(hx.getColdAmount() == 500 && hx.getSteamAmount() == 2000 && hx.getHotAmount() == 0
                    && hx.getWaterAmount() == 0, "Expected five complete salt and water batches");
            var steam = port(h, HX, Direction.UP);
            for (var turbine : bank)
                route(h, steam, turbine.getFluidHandler(Direction.WEST), 100);
            route(h, steam, port(h, HEAD.above(2), Direction.UP), 1600);
        });
        h.runAfterDelay(155, () -> {
            KineticBlockEntity shaft = h.getBlockEntity(HEAD.north(2));
            h.assertTrue(mega.hasNetwork() && mega.getOrCreateNetwork().getActualCapacityOf(mega) == 131072
                            && Math.abs(shaft.getSpeed()) == 64 && mega.getOrCreateNetwork().calculateStress() > 0,
                    "Mega turbine failed to drive the loaded 64 RPM network at 131,072 SU");
            for (var turbine : bank)
                h.assertTrue(turbine.getAllocatedSu() > 0 && turbine.getGeneratedSpeed() == 32,
                        "A 32 RPM turbine in the bank was starved");
        });
        h.runAfterDelay(530, () -> {
            for (var turbine : bank)
                route(h, turbine.getFluidHandler(Direction.UP), vat.getFluidHandler(), 100);
            route(h, port(h, HEAD.below(2), Direction.DOWN), vat.getFluidHandler(), 1600);
            h.assertTrue(mega.getAllocatedSu() == 0 && mega.getSteamAmount() == 0 && vat.getInputAmount() == 2000,
                    "Steam was lost between the turbines and the condenser");
        });
        h.runAfterDelay(665, () -> {
            route(h, vat.getFluidHandler(), port(h, HX, Direction.WEST), 2000);
            h.assertTrue(hx.getWaterAmount() == 2000 && hx.getColdAmount() == 500 && vat.getOutputAmount() == 0,
                    "Condenser failed to return the original water and cooled salt totals");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 130)
    public static void megaNorthRotation(GameTestHelper h) { checkRing(h, Direction.NORTH); }
    @GameTest(template = "pacer_hall", timeoutTicks = 130)
    public static void megaSouthRotation(GameTestHelper h) { checkRing(h, Direction.SOUTH); }
    @GameTest(template = "pacer_hall", timeoutTicks = 130)
    public static void megaWestRotation(GameTestHelper h) { checkRing(h, Direction.WEST); }
    @GameTest(template = "pacer_hall", timeoutTicks = 130)
    public static void megaEastRotation(GameTestHelper h) { checkRing(h, Direction.EAST); }

    private static void checkRing(GameTestHelper h, Direction front) {
        BlockPos center = HEAD.above(3);
        var right = front.getClockWise();
        for (int x = -2; x <= 2; x++)
            for (int y = -2; y <= 2; y++)
                if (Math.max(Math.abs(x), Math.abs(y)) == 2)
                    h.setBlock(center.relative(right, x).above(y), PacerBlocks.MEGA_TURBINE_CASING.get());
        h.setBlock(center, PacerBlocks.MEGA_TURBINE.get().defaultBlockState().setValue(MegaTurbineBlock.FACING, front));
        h.setBlock(center.relative(front), PacerBlocks.MEGA_TURBINE_SHAFT.get().defaultBlockState()
                .setValue(MegaTurbineShaftBlock.AXIS, front.getAxis()));
        h.setBlock(center.relative(front, 2), AllBlocks.SHAFT.get().defaultBlockState()
                .setValue(BlockStateProperties.AXIS, front.getAxis()));
        MegaTurbineBlockEntity turbine = h.getBlockEntity(center);
        KineticBlockEntity shaft = h.getBlockEntity(center.relative(front, 2));
        h.runAfterDelay(12, () -> {
            h.assertTrue(turbine.isAssembled(), "Failed to assemble " + front);
            h.assertTrue(port(h, center.above(2), Direction.UP).fill(ReactionVatBlockEntity.steamStack(4000),
                    FluidAction.EXECUTE) == 4000, "Inlet rejected steam");
        });
        h.runAfterDelay(28, () -> {
            h.assertTrue(turbine.getAllocatedSu() == 131072 && Math.abs(shaft.getSpeed()) == 64, "No power " + front);
            h.setBlock(center.relative(right).above(), Blocks.STONE);
        });
        h.runAfterDelay(48, () -> {
            h.assertTrue(!turbine.isAssembled() && turbine.getAllocatedSu() == 0 && shaft.getSpeed() == 0, "Blocked rotor spinning " + front);
            h.setBlock(center.relative(right).above(), Blocks.AIR);
        });
        h.runAfterDelay(72, () -> {
            int drained = port(h, center.below(2), Direction.DOWN).drain(4000, FluidAction.EXECUTE).getAmount();
            h.assertTrue(drained > 0 && drained + turbine.getSteamAmount() == 4000
                    && turbine.getAllocatedSu() == 131072 && Math.abs(shaft.getSpeed()) == 64, "Bad restart " + front);
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 190)
    public static void condenserReportsRealOutputAndStopsWhenBlocked(GameTestHelper h) {
        h.setBlock(VAT, ModBlocks.REACTION_VAT.get());
        h.setBlock(VAT.east(), ModBlocks.REACTION_VAT.get());
        h.setBlock(VAT.east(2), AllBlocks.DISPLAY_LINK.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        fan(h, Direction.NORTH);
        h.setBlock(VAT.north().below(), Blocks.PACKED_ICE);
        ReactionVatBlockEntity vat = h.getBlockEntity(VAT);
        DisplayLinkBlockEntity link = h.getBlockEntity(VAT.east(2));
        var fluid = vat.getFluidHandler();
        fluid.fill(new FluidStack((Fluid) ModFluids.SPENT_STEAM.getSource(), 4000), FluidAction.EXECUTE);
        h.runAfterDelay(55, () -> {
            var rows = ModDisplaySources.REACTION_VAT.get().provideText(new DisplayLinkContext(h.getLevel(), link),
                    new DisplayTargetStats(6, 80, null));
            h.assertTrue(DisplaySource.getAll(h.getLevel(), h.absolutePos(VAT.east()))
                    .contains(ModDisplaySources.REACTION_VAT.get()), "Missing satellite display source");
            h.assertTrue(vat.getPoolSize() == 2 && vat.getCoolingTier() == ReactionVatBlockEntity.CoolingTier.FROST
                    && vat.mode() == ReactionVatBlockEntity.Mode.CONDENSING && vat.outputRate() == 500
                    && rows.contains(vat.modeLabel()) && rows.contains(vat.rateLabel()),
                    "Reported capacity instead of measured water output " + rows + " " + vat.outputRate());
            fluid.fill(new FluidStack(Fluids.WATER, 8000), FluidAction.EXECUTE);
        });
        h.runAfterDelay(100, () -> {
            h.assertTrue(vat.mode() == ReactionVatBlockEntity.Mode.IDLE && vat.outputRate() == 0
                    && vat.getInputAmount() > 0 && vat.getOutputAmount() == 8000, "Blocked vat still active");
            fluid.drain(8000, FluidAction.EXECUTE);
            fluid.drain(8000, FluidAction.EXECUTE);
            fluid.fill(ReactionVatBlockEntity.volatileStack(2000), FluidAction.EXECUTE);
        });
        h.runAfterDelay(155, () -> {
            h.assertTrue(vat.mode() == ReactionVatBlockEntity.Mode.SYNTHETIC && vat.outputRate() == 300
                    && vat.getSyntheticAmount() > 0, "Synthetic cooling mislabeled");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall")
    public static void largeCondenserCapacityAndLimit(GameTestHelper h) {
        int previous = ModConfig.REACTION_VAT_MAX_POOL_BLOCKS.get();
        try {
            ModConfig.REACTION_VAT_MAX_POOL_BLOCKS.set(64);
            for (int x = 1; x <= 8; x++) for (int z = 1; z <= 8; z++)
                h.setBlock(new BlockPos(x, 2, z), ModBlocks.REACTION_VAT.get());
            ReactionVatBlockEntity vat = h.getBlockEntity(new BlockPos(1, 2, 1));
            ReactionVatBlockEntity end = h.getBlockEntity(new BlockPos(8, 2, 8));
            h.assertTrue(vat.getPoolSize() == 64 && end.getControllerBE() == vat
                    && end.getFluidHandler().fill(ReactionVatBlockEntity.steamStack(256001), FluidAction.EXECUTE) == 256000,
                    "64-vat reservoir failed");
            h.setBlock(new BlockPos(9, 2, 8), ModBlocks.REACTION_VAT.get());
            ReactionVatBlockEntity extra = h.getBlockEntity(new BlockPos(9, 2, 8));
            h.assertTrue(extra.isController() && extra.getPoolSize() == 1 && vat.getInputAmount() == 256000,
                    "65th vat joined or lost steam");
        } finally {
            ModConfig.REACTION_VAT_MAX_POOL_BLOCKS.set(previous);
        }
        h.succeed();
    }
}
