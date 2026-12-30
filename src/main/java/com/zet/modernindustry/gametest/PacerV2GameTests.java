package com.zet.modernindustry.gametest;

import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE;

import java.util.Optional;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.compat.display.ModDisplaySources;
import com.zet.modernindustry.power.pacer.BoreholeCasingBlock;
import com.zet.modernindustry.power.pacer.CavityDissolverBlockEntity;
import com.zet.modernindustry.power.pacer.CavityValidator;
import com.zet.modernindustry.power.pacer.HeatExchangerBlock;
import com.zet.modernindustry.power.pacer.HeatExchangerBlockEntity;
import com.zet.modernindustry.power.pacer.PacerConsoleBlockEntity;
import com.zet.modernindustry.power.pacer.PacerNozzleBlock;
import com.zet.modernindustry.power.pacer.PacerPortBlockEntity;
import com.zet.modernindustry.power.pacer.PressureReliefValveBlockEntity;
import com.zet.modernindustry.power.pacer.SaltDomeProbeItem;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.ModWorldgen;
import com.zet.modernindustry.registry.PacerBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public class PacerV2GameTests {
    private static final BlockPos HEAD = new BlockPos(10, 21, 10);
    private static final BlockPos CENTER = HEAD.below(11);

    private static IFluidHandler port(GameTestHelper h, BlockPos pos, Direction face) {
        return h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(pos), face);
    }

    private static FluidStack salt(int amount) {
        return new FluidStack((Fluid) ModFluids.MOLTEN_SALT.getSource(), amount);
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 120)
    public static void brokenRingClosesCachedManifold(GameTestHelper h) {
        var c = PacerCavityGameTests.build(h, 3);
        var inlet = port(h, HEAD, Direction.EAST);
        BlockPos ring = HEAD.below(4);
        h.runAfterDelay(4, () -> {
            h.assertTrue(c.isFormed() && c.depth() == 8 && c.efficiency() == 1, "Minimum depth");
            PacerCavityGameTests.wrench(h, ring, false);
            h.assertTrue(h.getBlockState(ring).getValue(BoreholeCasingBlock.WINDOWED)
                    && h.getBlockState(ring).getValue(BoreholeCasingBlock.ASSEMBLED), "Window toggle lost assembly");
            h.assertTrue(port(h, HEAD, Direction.UP) == null && inlet.fill(salt(150000), SIMULATE) == 128000
                    && c.coldSalt() == 0 && inlet.fill(salt(500), EXECUTE) == 500, "Bad surface intake");
            h.setBlock(ring, Blocks.AIR);
        });
        h.runAfterDelay(32, () -> {
            h.assertTrue(!c.isFormed() && c.problemPosition().equals(h.absolutePos(ring))
                    && !h.getBlockState(HEAD.below()).getValue(BoreholeCasingBlock.ASSEMBLED)
                    && inlet.fill(salt(500), EXECUTE) == 0 && c.coldSalt() == 500, "Broken ring accepted fluid");
            h.setBlock(ring, PacerBlocks.BOREHOLE_CASING.get());
        });
        h.runAfterDelay(60, () -> {
            h.assertTrue(c.isFormed() && inlet.fill(salt(500), EXECUTE) == 500, "Riser did not reconnect");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall")
    public static void domePenetrationsAndLeak(GameTestHelper h) {
        var c = PacerCavityGameTests.build(h, 3);
        var hole = HEAD.above(5).west(2);
        h.setBlock(HEAD.east(5).above(), AllBlocks.FLUID_PIPE.get());
        h.setBlock(HEAD.west(5).above(), AllBlocks.SHAFT.get());
        h.runAfterDelay(5, () -> {
            h.assertTrue(c.isFormed(), "Create penetrations failed " + c.status());
            h.setBlock(hole, Blocks.AIR);
        });
        h.runAfterDelay(35, () -> {
            h.assertTrue(!c.isFormed() && c.problemPosition().equals(h.absolutePos(hole)), "Wrong leak " + c.status());
            var reg = h.getLevel().registryAccess();
            c.loadWithComponents(c.saveWithFullMetadata(reg), reg);
        });
        h.runAfterDelay(42, () -> {
            h.assertTrue(!c.isFormed() && c.problemPosition().equals(h.absolutePos(hole)), "Leak moved on reload");
            h.setBlock(hole, Blocks.GLASS);
        });
        h.runAfterDelay(75, () -> {
            h.assertTrue(c.isFormed(), "Roof repair failed");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall")
    public static void naturalAndMinedCavities(GameTestHelper h) {
        for (boolean mined : new boolean[]{false, true}) {
            for (int x = -3; x <= 3; x++) for (int y = -3; y <= 3; y++) for (int z = -3; z <= 3; z++) {
                boolean hollow = mined ? x * x + y * y + z * z <= 5
                        : Math.abs(x) < 3 && Math.abs(y) < 3 && Math.abs(z) < 3;
                h.setBlock(CENTER.offset(x, y, z), hollow ? Blocks.AIR : PacerBlocks.ROCK_SALT.get());
            }
            h.setBlock(CENTER.above(3), PacerBlocks.BOREHOLE_CASING.get());
            h.setBlock(CENTER.below(3), PacerBlocks.SUMP_DRAIN.get());
            h.setBlock(CENTER.above(2).east(mined ? 2 : 3), PacerBlocks.SPRAY_NOZZLE.get()
                    .defaultBlockState().setValue(PacerNozzleBlock.FACING, Direction.WEST));
            var throat = h.absolutePos(CENTER.above(3));
            var scan = CavityValidator.scanCavity(h.getLevel(), throat);
            h.assertTrue(scan.valid() && scan.backing() == CavityValidator.Backing.NATURAL, "Salt cavity " + scan);
            h.setBlock(CENTER.north(3), Blocks.STONE);
            scan = CavityValidator.scanCavity(h.getLevel(), throat);
            h.assertTrue(!scan.valid() && scan.position().equals(h.absolutePos(CENTER.north(3))), "Stone wall " + scan);
        }
        h.succeed();
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 150)
    public static void dissolverStopsBeforeObstructionAndReloads(GameTestHelper h) {
        for (int i = 1; i <= 8; i++) h.setBlock(HEAD.below(i), PacerBlocks.BOREHOLE_CASING.get());
        h.setBlock(HEAD, PacerBlocks.CAVITY_DISSOLVER.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
        h.setBlock(HEAD.west(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.EAST));
        h.setBlock(CENTER, PacerBlocks.ROCK_SALT.get());
        h.setBlock(CENTER.below(), Blocks.STONE);
        CavityDissolverBlockEntity rig = h.getBlockEntity(HEAD);
        port(h, HEAD, Direction.UP).fill(new FluidStack(Fluids.WATER, 1000), EXECUTE);
        h.runAfterDelay(45, () -> {
            h.assertTrue(rig.getSpeed() != 0 && rig.getWaterAmount() == 1000 && rig.getOutputStack().isEmpty()
                    && h.getBlockState(CENTER).is(PacerBlocks.ROCK_SALT.get()), "Mined through obstruction");
            h.setBlock(CENTER.below(), Blocks.AIR);
        });
        h.runAfterDelay(100, () -> {
            var reg = h.getLevel().registryAccess();
            rig.loadWithComponents(rig.saveWithFullMetadata(reg), reg);
            h.assertTrue(rig.getWaterAmount() == 750 && rig.getOutputStack().getCount() == 4
                    && h.getBlockState(CENTER).isAir(), "Mining cost, yield or save failed");
            var items = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(HEAD), Direction.UP);
            h.assertTrue(items != null && !items.insertItem(0, ModItems.SALT.asStack(), false).isEmpty()
                    && items.extractItem(0, 64, true).getCount() == 4, "Dissolver output direction");
            var water = port(h, HEAD, Direction.UP);
            h.setBlock(HEAD, Blocks.AIR);
            h.assertTrue(items.extractItem(0, 64, false).isEmpty() && water.drain(500, EXECUTE).isEmpty()
                    && water.fill(new FluidStack(Fluids.WATER, 1000), EXECUTE) == 0, "Stale dissolver ports");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall")
    public static void oldBoxRecoversEverything(GameTestHelper h) {
        BlockPos pos = CENTER.north(3);
        h.setBlock(pos, PacerBlocks.PACER_CONSOLE.get());
        PacerConsoleBlockEntity c = h.getBlockEntity(pos);
        var reg = h.getLevel().registryAccess();
        var tag = c.saveWithFullMetadata(reg);
        tag.remove("PacerVersion");
        tag.putString("Phase", "DROPPING");
        tag.putBoolean("Auto", true);
        tag.putBoolean("Formed", true);
        tag.putLong("Min", h.absolutePos(CENTER.offset(-3, -3, -3)).asLong());
        tag.putLong("Max", h.absolutePos(CENTER.offset(3, 3, 3)).asLong());
        tag.putInt("Cold", 1400);
        tag.putInt("Hot", 112);
        tag.putInt("Pressure", 250);
        tag.put("Charges", ModItems.STANDARD_PULSE_CHARGE.asStack(2).save(reg));
        c.loadWithComponents(tag, reg);
        h.runAfterDelay(5, () -> {
            h.assertTrue(c.recovering() && !c.automatic() && c.chargeCount() == 2, "Old box resumed");
            c.loadWithComponents(c.saveWithFullMetadata(reg), reg);
            var player = h.makeMockPlayer(GameType.SURVIVAL);
            c.interact(player);
            h.assertTrue(c.chargeCount() == 0 && player.getInventory().countItem(ModItems.STANDARD_PULSE_CHARGE.get()) == 2,
                    "Charge recovery");
            var recovery = port(h, pos, Direction.DOWN);
            h.assertTrue(recovery.drain(2000, SIMULATE).getAmount() == 1400 && c.coldSalt() == 1400
                    && recovery.drain(2000, EXECUTE).getAmount() == 1400
                    && recovery.drain(2000, EXECUTE).getAmount() == 112
                    && recovery.drain(2000, EXECUTE).getAmount() == 250
                    && recovery.drain(2000, EXECUTE).isEmpty(), "Fluid recovery");
            PacerCavityGameTests.wrench(h, pos, true);
            h.assertTrue(h.getBlockState(pos).isAir(), "Cannot pick up emptied legacy console");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall")
    public static void reliefExhaustStaysInDome(GameTestHelper h) {
        var c = PacerCavityGameTests.build(h, 3);
        var vent = HEAD.east(4).above(2);
        var glass = vent.east();
        var hall = glass.east();
        h.setBlock(vent, PacerBlocks.PRESSURE_RELIEF_VALVE.get());
        h.setBlock(hall, PacerBlocks.MEGA_TURBINE_CASING.get());
        h.setBlock(vent.north(), AllBlocks.DISPLAY_LINK.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.NORTH));
        var reg = h.getLevel().registryAccess();
        var tag = c.saveWithFullMetadata(reg);
        tag.putInt("Pressure", PacerConsoleBlockEntity.gasCapacity() * 9 / 10);
        c.loadWithComponents(tag, reg);
        h.runAfterDelay(8, () -> {
            PressureReliefValveBlockEntity be = h.getBlockEntity(vent);
            int cap = PacerConsoleBlockEntity.gasCapacity();
            h.assertTrue(c.isFormed() && be.isVenting() && c.domePressure() == cap * 3 / 20 && c.gas() == cap * 3 / 4,
                    "Relief failed to transfer pressure " + c.status());
            DisplayLinkBlockEntity link = h.getBlockEntity(vent.north());
            var rows = ModDisplaySources.PACER.get().provideText(new DisplayLinkContext(h.getLevel(), link),
                    new DisplayTargetStats(4, 80, null));
            h.assertTrue(DisplaySource.getAll(h.getLevel(), h.absolutePos(vent)).contains(ModDisplaySources.PACER.get())
                    && rows.contains(be.sealLabel()) && rows.contains(be.pressureLabel()) && be.lift(0) == 1,
                    "Relief instrument missing or poppet stuck " + rows);
            h.setBlock(HEAD.above(5), Blocks.AIR);
        });
        h.runAfterDelay(45, () -> {
            h.assertTrue(!c.isFormed() && c.domePressure() == 0 && h.getBlockState(vent).isAir()
                    && h.getBlockState(hall).is(PacerBlocks.MEGA_TURBINE_CASING.get()), "Uncontained burst");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall")
    public static void depthEfficiencyCapped(GameTestHelper h) {
        var head = h.absolutePos(HEAD);
        for (int i = 1; i <= 16; i++) h.setBlock(HEAD.below(i), PacerBlocks.BOREHOLE_CASING.get());
        var scan = CavityValidator.scanBorehole(h.getLevel(), head);
        var deep = new CavityValidator.Borehole(head.below(96), 96, "", head);
        h.assertTrue(scan.valid() && scan.depth() == 16 && scan.efficiency() > 1
                && scan.efficiency() < deep.efficiency() && deep.efficiency() == ModConfig.pacerDepthEfficiencyCap(),
                "Depth scaling");
        h.setBlock(HEAD.below(10), Blocks.AIR);
        var cut = CavityValidator.scanBorehole(h.getLevel(), head);
        h.assertTrue(cut.issue().equals("borehole_broken") && cut.position().equals(head.below(10)), "Broken ring");
        h.succeed();
    }

    @GameTest(template = "pacer_geology")
    public static void domeWorldgenHeightAndNoClipping(GameTestHelper h) {
        var level = h.getLevel();
        var generator = level.getChunkSource().getGenerator();
        var placed = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE)
                .get(ModernIndustry.asResource("rock_salt_dome"));
        var height = placed.placement().stream().filter(HeightRangePlacement.class::isInstance)
                .findFirst().orElseThrow();
        var context = new PlacementContext(level, generator, Optional.of(placed));
        var random = RandomSource.create(7421);
        boolean[] heights = new boolean[41];
        for (int i = 0; i < 2048; i++) {
            int y = height.getPositions(context, random, BlockPos.ZERO).findFirst().orElseThrow().getY();
            h.assertTrue(y >= 0 && y <= 40, "Dome height " + y);
            heights[y] = true;
        }
        for (int i = 0; i < heights.length; i++) h.assertTrue(heights[i], "Missing dome height " + i);

        var center = h.absolutePos(new BlockPos(16, 16, 16)).atY(20);
        for (Direction side : Direction.values())
            for (int r = 1; r <= 16; r++) level.setBlockAndUpdate(center.relative(side, r), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(center, Blocks.DEEPSLATE.defaultBlockState());
        level.setBlockAndUpdate(center.north().east(), Blocks.DIAMOND_ORE.defaultBlockState());
        boolean previous = ModConfig.pacerGenerateDomes();
        try {
            ModConfig.PACER_GENERATE_DOMES.set(false);
            h.assertTrue(!ModWorldgen.DOME.get().place(NoneFeatureConfiguration.INSTANCE, level, generator, random, center)
                    && level.getBlockState(center).is(Blocks.DEEPSLATE), "Disabled dome changed the world");
            ModConfig.PACER_GENERATE_DOMES.set(true);
            // Probe each radius on all six axes. The two extreme X and Z tips cross chunk boundaries.
            for (int radius = 12; radius <= 15; radius++) {
                long seed = random.nextLong();
                while (12 + RandomSource.create(seed).nextInt(4) != radius) seed = random.nextLong();
                h.assertTrue(ModWorldgen.DOME.get().place(NoneFeatureConfiguration.INSTANCE, level, generator,
                        RandomSource.create(seed), center), "Missing dome " + radius);
                for (Direction side : Direction.values()) {
                    h.assertTrue(level.getBlockState(center.relative(side, radius)).is(PacerBlocks.ROCK_SALT.get())
                            && level.getBlockState(center.relative(side, radius + 1)).is(Blocks.STONE),
                            "Clipped or oversize dome " + side + " " + radius);
                }
            }
            h.assertTrue(level.getBlockState(center.north().east()).is(Blocks.DIAMOND_ORE)
                    && level.isEmptyBlock(center.south().east()), "Dome filled ore or air");
        } finally {
            ModConfig.PACER_GENERATE_DOMES.set(previous);
        }
        h.succeed();
    }

    @GameTest(template = "pacer_geology")
    public static void saltDomeProbeLocatesNearestDome(GameTestHelper h) {
        var level = h.getLevel();
        var origin = h.absolutePos(new BlockPos(15, 15, 15)).atY(25);
        var target = origin.below();
        level.setBlockAndUpdate(target, PacerBlocks.ROCK_SALT.get().defaultBlockState());
        level.setBlockAndUpdate(origin.above(7), PacerBlocks.ROCK_SALT.get().defaultBlockState());
        level.setBlockAndUpdate(origin.east(4), PacerBlocks.ROCK_SALT.get().defaultBlockState());
        h.assertTrue(target.equals(SaltDomeProbeItem.findNearestRockSalt(level, origin)),
                "Probe skipped nearer salt beneath the player");
        int x = origin.getX() >> 4, z = origin.getZ() >> 4;
        for (int i = 1; i < 256; i++) {
            if (level.hasChunk(x + i, z)) continue;
            SaltDomeProbeItem.findNearestRockSalt(level, new BlockPos((x + i) << 4, 25, origin.getZ()));
            h.assertTrue(!level.hasChunk(x + i, z), "Probe requested an unloaded chunk");
            h.succeed();
            return;
        }
        h.fail("No unloaded boundary");
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 1700)
    public static void dissolverExcavatesUsableCavern(GameTestHelper h) {
        for (BlockPos p : BlockPos.betweenClosed(CENTER.offset(-3, -3, -3), CENTER.offset(3, 3, 3)))
            h.setBlock(p.immutable(), PacerBlocks.ROCK_SALT.get());
        for (int i = 1; i <= 8; i++) h.setBlock(HEAD.below(i), PacerBlocks.BOREHOLE_CASING.get());
        h.setBlock(HEAD, PacerBlocks.CAVITY_DISSOLVER.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
        h.setBlock(HEAD.west(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.EAST));
        SmartBlockEntity motor = h.getBlockEntity(HEAD.west());
        motor.getBehaviour(ScrollValueBehaviour.TYPE).setValue(64);
        int[] supplied = {0}, extracted = {0}, last = {-100}, blocks = {0};
        h.onEachTick(() -> {
            int tick = (int) h.getTick();
            CavityDissolverBlockEntity rig = h.getBlockEntity(HEAD);
            if (tick < 30) {
                h.assertTrue(rig.getDissolvedCount() == 0, "Dry rig mined salt");
                return;
            }
            if (tick % 20 == 10)
                supplied[0] += port(h, HEAD, Direction.UP).fill(new FluidStack(Fluids.WATER, 8000), EXECUTE);
            if (rig.getDissolvedCount() != blocks[0]) {
                h.assertTrue(tick - last[0] >= 20 && rig.getDissolvedCount() == blocks[0] + 1, "Mining throttle");
                blocks[0]++;
                last[0] = tick;
            }
            if (tick == 410) {
                h.assertTrue(blocks[0] == 16 && rig.getOutputStack().getCount() == 64, "Full output did not stall");
                // Recreate the block entity as a chunk load would. Reading NBT onto an
                // already running Create network member skips its initialization.
                var level = h.getLevel();
                var reg = level.registryAccess();
                var tag = rig.saveWithFullMetadata(reg);
                var pos = h.absolutePos(HEAD);
                level.removeBlockEntity(pos);
                level.setBlockEntity(BlockEntity.loadStatic(pos, h.getBlockState(HEAD), tag, reg));
                return;
            }
            if (tick == 412) h.assertTrue(rig.getSpeed() == 64 && rig.getDissolvedCount() == 16
                    && rig.getWaterAmount() == 8000, "Rig did not resume after reload " + rig.getSpeed());
            if (tick > 410) {
                var output = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(HEAD), Direction.UP);
                extracted[0] += output.extractItem(0, 64, false).getCount();
            }
            if (blocks[0] < 57 || tick - last[0] < 22) return;
            h.assertTrue(blocks[0] == 57 && extracted[0] == 228 && supplied[0] - rig.getWaterAmount() == 14250,
                    "Unexpected 7-block sphere cost");
            h.setBlock(CENTER.below(3), PacerBlocks.SUMP_DRAIN.get());
            h.setBlock(CENTER.above(2).east(2), PacerBlocks.SPRAY_NOZZLE.get()
                    .defaultBlockState().setValue(PacerNozzleBlock.FACING, Direction.WEST));
            var scan = CavityValidator.scanCavity(h.getLevel(), h.absolutePos(CENTER.above(3)));
            h.assertTrue(scan.valid() && scan.backing() == CavityValidator.Backing.NATURAL, "Unusable cavity " + scan);
            h.succeed();
        });
    }

    @GameTest(template = "pacer_geology", timeoutTicks = 240)
    public static void maximumDepthDropAndHeatBudget(GameTestHelper h) {
        var c = PacerCavityGameTests.build(h, 3, 96);
        BlockPos head = CENTER.above(99), bank = head.east(3);
        var inlet = port(h, head, Direction.WEST);
        PacerPortBlockEntity hatch = h.getBlockEntity(head.above());
        HeatExchangerBlockEntity exchanger = h.getBlockEntity(bank);
        h.runAfterDelay(5, () -> {
            h.assertTrue(c.isFormed() && c.depth() == 96 && c.efficiency() == 1.65, "Deep shaft " + c.status());
            h.assertTrue(inlet.fill(salt(128001), EXECUTE) == 128000 && inlet.fill(salt(1), EXECUTE) == 0,
                    "Reservoir overflow");
            hatch.insertItem(0, ModItems.STANDARD_PULSE_CHARGE.asStack(), false);
            h.useBlock(head.north());
        });
        h.runAfterDelay(58, () -> {
            h.assertTrue(hatch.dropDistance() == 100 && hatch.dropProgress(0) > 0, "Clipped charge");
            var reg = h.getLevel().registryAccess();
            c.loadWithComponents(c.saveWithFullMetadata(reg), reg);
        });
        h.runAfterDelay(160, () -> {
            var hot = inlet.drain(100, EXECUTE);
            h.assertTrue(c.hotSalt() == 29900 && c.coldSalt() == 98000 && c.heatStore() == 0 && hot.getAmount() == 100,
                    "Riser batch: hot=" + c.hotSalt() + " cold=" + c.coldSalt() + " heat=" + c.heatStore());
            Direction back = h.getBlockState(bank).getValue(HeatExchangerBlock.FACING).getOpposite();
            exchanger.getFluidHandler(back).fill(hot, EXECUTE);
            exchanger.getFluidHandler(back.getClockWise()).fill(new FluidStack(Fluids.WATER, 32), EXECUTE);
        });
        h.runAfterDelay(185, () -> {
            h.assertTrue(exchanger.getHotAmount() == 100 && exchanger.getSteamAmount() == 0, "Borrowed water");
            Direction front = h.getBlockState(bank).getValue(HeatExchangerBlock.FACING);
            exchanger.getFluidHandler(front.getCounterClockWise()).fill(new FluidStack(Fluids.WATER, 1), EXECUTE);
        });
        h.runAfterDelay(210, () -> {
            h.assertTrue(exchanger.getColdAmount() == 100 && exchanger.getSteamAmount() == 33
                    && exchanger.getWaterAmount() == 0 && exchanger.getHotAmount() == 0, "Depth energy imbalance");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall")
    public static void wellheadReportsThroughCreateLink(GameTestHelper h) {
        var c = PacerCavityGameTests.build(h, 3);
        h.setBlock(HEAD.east(), AllBlocks.DISPLAY_LINK.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        h.runAfterDelay(6, () -> {
            DisplayLinkBlockEntity link = h.getBlockEntity(HEAD.east());
            var context = new DisplayLinkContext(h.getLevel(), link);
            var rows = ModDisplaySources.PACER.get().provideText(context, new DisplayTargetStats(12, 80, null));
            h.assertTrue(DisplaySource.getAll(h.getLevel(), h.absolutePos(HEAD)).contains(ModDisplaySources.PACER.get())
                    && c.isFormed() && rows.contains(c.riserLabel()) && rows.contains(c.domeLabel())
                    && rows.contains(c.status()), "Missing surface readings " + rows);
            h.setBlock(HEAD.above(5), Blocks.AIR);
        });
        h.runAfterDelay(35, () -> {
            DisplayLinkBlockEntity link = h.getBlockEntity(HEAD.east());
            var rows = ModDisplaySources.PACER.get().provideText(new DisplayLinkContext(h.getLevel(), link),
                    new DisplayTargetStats(12, 80, null));
            h.assertTrue(!c.isFormed() && rows.contains(c.domeLabel()) && rows.contains(c.status())
                    && port(h, HEAD, Direction.WEST).fill(salt(500), EXECUTE) == 0,
                    "Wellhead lost leak diagnostics or kept pumping " + rows);
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall")
    public static void reliefBurstProtectsTurbineHall(GameTestHelper h) {
        var c = PacerCavityGameTests.build(h, 3);
        var vent = HEAD.west(4).above(2);
        h.setBlock(vent, PacerBlocks.PRESSURE_RELIEF_VALVE.get());
        h.setBlock(vent.west(2), PacerBlocks.MEGA_TURBINE_CASING.get());
        var reg = h.getLevel().registryAccess();
        var tag = c.saveWithFullMetadata(reg);
        tag.putInt("Pressure", PacerConsoleBlockEntity.gasCapacity());
        tag.putInt("DomePressure", PacerConsoleBlockEntity.gasCapacity() - 200);
        c.loadWithComponents(tag, reg);
        h.runAfterDelay(45, () -> {
            h.assertTrue(!c.isFormed() && c.domePressure() == 0, "Dome still sealed after burst " + c.status());
            h.assertTrue(h.getBlockState(vent).isAir(), "Overloaded valve survived");
            h.assertTrue(h.getBlockState(vent.west()).isAir(), "Glass behind the valve survived");
            h.assertTrue(h.getBlockState(vent.west(2)).is(PacerBlocks.MEGA_TURBINE_CASING.get()),
                    "Relief burst escaped the dome");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall")
    public static void nozzleMarkerPointsAtValidWall(GameTestHelper h) {
        for (boolean mined : new boolean[]{true, false}) {
            for (int x = -3; x <= 3; x++) for (int y = -3; y <= 3; y++) for (int z = -3; z <= 3; z++) {
                boolean hollow = mined ? x * x + y * y + z * z <= 5
                        : Math.abs(x) < 3 && Math.abs(y) < 3 && Math.abs(z) < 3;
                h.setBlock(CENTER.offset(x, y, z), hollow ? Blocks.AIR
                        : mined ? PacerBlocks.ROCK_SALT.get() : PacerBlocks.CAVITY_LINER.get());
            }
            h.setBlock(CENTER.above(3), PacerBlocks.BOREHOLE_CASING.get());
            h.setBlock(CENTER.below(3), PacerBlocks.SUMP_DRAIN.get());
            var throat = h.absolutePos(CENTER.above(3));
            var scan = CavityValidator.scanCavity(h.getLevel(), throat);
            h.assertTrue(!scan.valid() && "nozzles".equals(scan.issue()), "Expected nozzles issue: " + scan);
            h.assertTrue(!scan.position().equals(throat.below()), "Nozzle hint pointed at drop shaft");
            Direction inward = Direction.getNearest(
                    throat.getX() - scan.position().getX(), 0, throat.getZ() - scan.position().getZ());
            h.getLevel().setBlockAndUpdate(scan.position(), PacerBlocks.SPRAY_NOZZLE.get()
                    .defaultBlockState().setValue(PacerNozzleBlock.FACING, inward));
            scan = CavityValidator.scanCavity(h.getLevel(), throat);
            if (mined) {
                h.assertTrue(scan.valid(), "First suggested nozzle failed for sphere: " + scan);
            } else {
                h.assertTrue(!scan.valid() && "nozzles".equals(scan.issue()), "Expected second nozzle hint: " + scan);
                h.assertTrue(!scan.position().equals(throat.below()), "Second nozzle hint pointed at drop shaft");
                inward = Direction.getNearest(
                        throat.getX() - scan.position().getX(), 0, throat.getZ() - scan.position().getZ());
                h.getLevel().setBlockAndUpdate(scan.position(), PacerBlocks.SPRAY_NOZZLE.get()
                        .defaultBlockState().setValue(PacerNozzleBlock.FACING, inward));
                scan = CavityValidator.scanCavity(h.getLevel(), throat);
                h.assertTrue(scan.valid(), "Suggested nozzles failed for lined box: " + scan);
            }
        }
        h.succeed();
    }

    @GameTest(template = "pacer_hall", batch = "configToggle")
    public static void domeVolumeAndTooLargeFeedback(GameTestHelper h) {
        var c = PacerCavityGameTests.build(h, 3);
        var head = h.absolutePos(HEAD);
        h.runAfterDelay(5, () -> {
            h.assertTrue(c.isFormed(), "Fixture failed to form: " + c.status());
            var sealed = CavityValidator.scanContainmentDome(h.getLevel(), head);
            h.assertTrue(sealed.valid() && sealed.airVolume() > 256
                    && sealed.spanX() == 9 && sealed.spanZ() == 9 && sealed.spanY() == 8,
                    "Unexpected dome metrics: " + sealed);
            var label = (TranslatableContents) c.domeLabel().getContents();
            h.assertTrue("modernindustry.pacer.dome_sealed".equals(label.getKey())
                    && label.getArgs().length == 4
                    && Integer.valueOf(sealed.airVolume()).equals(label.getArgs()[2])
                    && Integer.valueOf(ModConfig.pacerDomeMaxVolume()).equals(label.getArgs()[3]),
                    "Unexpected domeLabel: " + c.domeLabel());
            var reg = h.getLevel().registryAccess();
            var saved = c.saveWithFullMetadata(reg);
            c.loadWithComponents(saved, reg);
            h.assertTrue(saved.getInt("DomeAir") == sealed.airVolume()
                    && saved.getInt("DomeLimit") == ModConfig.pacerDomeMaxVolume(),
                    "Dome metrics not persisted");
            int previous = ModConfig.PACER_DOME_MAX_VOLUME.get();
            try {
                ModConfig.PACER_DOME_MAX_VOLUME.set(256);
                var large = CavityValidator.scanContainmentDome(h.getLevel(), head);
                h.assertTrue("dome_too_large".equals(large.issue()) && large.position().equals(head)
                        && large.airVolume() == 257 && large.spanX() > 0 && large.spanY() > 0 && large.spanZ() > 0,
                        "Expected dome_too_large anchored at head: " + large);
            } finally {
                ModConfig.PACER_DOME_MAX_VOLUME.set(previous);
            }
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall")
    public static void exchangerPortsHintWhenDry(GameTestHelper h) {
        var c = PacerCavityGameTests.build(h, 3);
        var hxPos = HEAD.east(3);
        HeatExchangerBlockEntity hx = h.getBlockEntity(hxPos);
        h.runAfterDelay(2, () -> {
            var dry = new java.util.ArrayList<Component>();
            hx.addToGoggleTooltip(dry, false);
            boolean hasPorts = dry.stream().anyMatch(t -> t.getContents() instanceof TranslatableContents tc
                    && "modernindustry.pacer.hx.ports".equals(tc.getKey()));
            h.assertTrue(hasPorts, "Dry exchanger omitted port hint: " + dry);
            var back = h.getBlockState(hxPos).getValue(HeatExchangerBlock.FACING).getOpposite();
            var side = back.getClockWise();
            port(h, hxPos, back).fill(new FluidStack((Fluid) ModFluids.SUPERHEATED_MOLTEN_SALT.getSource(),
                    HeatExchangerBlockEntity.SALT_BATCH), EXECUTE);
            port(h, hxPos, side).fill(new FluidStack(Fluids.WATER, HeatExchangerBlockEntity.WATER_BATCH), EXECUTE);
            var ready = new java.util.ArrayList<Component>();
            hx.addToGoggleTooltip(ready, false);
            boolean stillHasPorts = ready.stream().anyMatch(t -> t.getContents() instanceof TranslatableContents tc
                    && "modernindustry.pacer.hx.ports".equals(tc.getKey()));
            h.assertTrue(!stillHasPorts && c != null, "Supplied exchanger kept port hint: " + ready);
            h.succeed();
        });
    }
}
