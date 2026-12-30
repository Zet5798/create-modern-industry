package com.zet.modernindustry.gametest;

import java.util.UUID;

import com.mojang.authlib.GameProfile;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.deployer.DeployerFakePlayer;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.content.logistics.funnel.FunnelBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.power.pacer.CavityValidator;
import com.zet.modernindustry.power.pacer.GasScrubberBlock;
import com.zet.modernindustry.power.pacer.GasScrubberBlockEntity;
import com.zet.modernindustry.power.pacer.PacerConsoleBlock;
import com.zet.modernindustry.power.pacer.PacerConsoleBlockEntity;
import com.zet.modernindustry.power.pacer.PacerNozzleBlock;
import com.zet.modernindustry.power.pacer.PacerPartBlock;
import com.zet.modernindustry.power.pacer.PacerPanelCleanup;
import com.zet.modernindustry.power.pacer.PacerPortBlockEntity;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.PacerBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public class PacerCavityGameTests {
    private static final BlockPos CENTER = new BlockPos(10, 10, 10);
    private static final BlockPos HEAD = CENTER.above(11);
    private static final BlockPos CONSOLE = HEAD.north();
    private static final BlockPos BREECH = HEAD.above();
    private static final BlockPos VALVE = HEAD.south();
    private static final BlockPos SPRAY = CENTER.east(3).above(2);
    private static final BlockPos WALL = CENTER.south(3);

    static PacerConsoleBlockEntity build(GameTestHelper h, int r) {
        return build(h, r, 8);
    }

    static PacerConsoleBlockEntity build(GameTestHelper h, int r, int depth) {
        for (BlockPos p : BlockPos.betweenClosed(CENTER.offset(-r, -r, -r), CENTER.offset(r, r, r))) {
            if (Math.abs(p.getX() - 10) == r || Math.abs(p.getY() - 10) == r || Math.abs(p.getZ() - 10) == r)
                h.setBlock(p.immutable(), PacerBlocks.CAVITY_LINER.get());
        }
        var head = CENTER.above(r + depth);
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) for (int y = -4; y <= 5; y++)
            if (Math.abs(x) == 5 || Math.abs(z) == 5 || y == -4 || y == 5)
                h.setBlock(head.offset(x, y, z), Blocks.GLASS);
        for (int i = 1; i <= depth; i++) h.setBlock(head.below(i), PacerBlocks.BOREHOLE_CASING.get());
        h.setBlock(head, PacerBlocks.WELLHEAD_FLANGE.get());
        if (!h.getBlockState(head.above()).is(PacerBlocks.DROP_BREECH.get()))
            h.setBlock(head.above(), PacerBlocks.DROP_BREECH.get());
        h.setBlock(head.south(), PacerBlocks.BLAST_VALVE.get());
        h.setBlock(head.east(3), PacerBlocks.HEAT_EXCHANGER.get());
        h.setBlock(head.north(2), PacerBlocks.GAS_SCRUBBER.get().defaultBlockState()
                .setValue(GasScrubberBlock.FACING, Direction.SOUTH));
        h.setBlock(CENTER.below(r), PacerBlocks.SUMP_DRAIN.get());
        for (Direction side : new Direction[]{Direction.EAST, Direction.WEST})
            h.setBlock(CENTER.relative(side, r).above(r - 1), PacerBlocks.SPRAY_NOZZLE.get()
                    .defaultBlockState().setValue(PacerNozzleBlock.FACING, side.getOpposite()));
        h.setBlock(head.north(), PacerBlocks.PACER_CONSOLE.get().defaultBlockState()
                .setValue(PacerConsoleBlock.FACING, Direction.NORTH));
        return h.getBlockEntity(head.north());
    }

    private static void back(GameTestHelper h, Block block) {
        for (int i = -2; i <= 2; i++)
            for (int j = -2; j <= 2; j++) {
                h.setBlock(CENTER.offset(i, j, 4), block);
                h.setBlock(CENTER.offset(i, j, -4), block);
                h.setBlock(CENTER.offset(4, i, j), block);
                h.setBlock(CENTER.offset(-4, i, j), block);
            }
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 180)
    public static void pacerThresholdReadsPressureWithoutDrain(GameTestHelper h) {
        var c = build(h, 3);
        var meter = CONSOLE.east();
        h.setBlock(meter, AllBlocks.THRESHOLD_SWITCH.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        ThresholdSwitchBlockEntity sensor = h.getBlockEntity(meter);
        sensor.onWhenAbove = 200;
        sensor.offWhenBelow = 100;
        h.runAfterDelay(5, () -> {
            load(h, 4000, 1);
            h.useBlock(CONSOLE);
        });
        h.runAfterDelay(140, () -> {
            h.assertTrue(sensor.getStockLevel() == 250 && sensor.getMaxLevel() == PacerConsoleBlockEntity.gasCapacity() && sensor.isPowered(),
                    "Pressure reading " + sensor.getStockLevel() + "/" + sensor.getMaxLevel());
            h.assertTrue(c.gas() == 250 && fluid(h, CONSOLE, Direction.NORTH) == null,
                    "Threshold Switch exposed an extraction route");
            h.succeed();
        });
    }

    static void wrench(GameTestHelper h, BlockPos pos, boolean pickup) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(pickup);
        var tool = AllItems.WRENCH.asStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        var absolute = h.absolutePos(pos);
        tool.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute), Direction.NORTH, absolute, false)));
    }

    private static void controlDrive(GameTestHelper h) {
        h.setBlock(CONSOLE.north(), PacerBlocks.GAS_SCRUBBER.get().defaultBlockState()
                .setValue(GasScrubberBlock.FACING, Direction.SOUTH));
        h.setBlock(VALVE.below(), AllBlocks.FLUID_VALVE.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.NORTH)
                .setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true));
        h.setBlock(VALVE.below().west(), AllBlocks.GEARSHIFT.get().defaultBlockState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        h.setBlock(VALVE.below().west(2), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.EAST));
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 400)
    public static void pacerManualEdgesAndReload(GameTestHelper h) {
        var c = build(h, 3);
        controlDrive(h);
        var face = CONSOLE.north();
        var trigger = face.below();
        var reverse = VALVE.below().west().north();
        h.runAfterDelay(35, () -> {
            load(h, 4000, 1);
            h.setBlock(trigger, Blocks.REDSTONE_BLOCK);
            wrench(h, face, false);
            wrench(h, face, false);
            h.assertTrue(c.manual(), "Scrubber did not select Manual");
        });
        h.runAfterDelay(40, () -> {
            h.assertTrue(!c.isPulsing(), "Held input fired on mode change");
            h.setBlock(trigger, Blocks.AIR);
        });
        h.runAfterDelay(45, () -> h.setBlock(trigger, Blocks.REDSTONE_BLOCK));
        h.runAfterDelay(48, () -> h.setBlock(trigger, Blocks.AIR));
        h.runAfterDelay(82, () -> {
            h.assertTrue(c.shouldCloseValve() && c.chargeCount() == 1, "Missing close request " + c.status());
            h.setBlock(trigger, Blocks.REDSTONE_BLOCK); // extra scrubber pulse ignored
        });
        h.runAfterDelay(90, () -> {
            h.assertTrue(c.chargeCount() == 1 && c.hotSalt() == 0, "Manual request bypassed seal");
            h.setBlock(reverse, Blocks.REDSTONE_BLOCK);
            h.setBlock(BREECH.above(), Blocks.REDSTONE_BLOCK); // held across reload must not replay
            reload(h, c);
            if (h.getBlockEntity(BREECH) instanceof PacerPortBlockEntity bp) reload(h, bp);
        });
        h.runAfterDelay(140, () -> {
            h.assertTrue(c.manual() && c.shouldCloseValve() && c.chargeCount() == 1, "Stale request replayed");
            h.setBlock(trigger, Blocks.AIR);
            h.setBlock(BREECH.above(), Blocks.AIR);
        });
        h.runAfterDelay(145, () -> h.setBlock(BREECH.above(), Blocks.REDSTONE_BLOCK));
        h.runAfterDelay(152, () -> {
            h.assertTrue(c.chargeCount() == 0 && c.shouldCloseValve(), "Fresh breech edge failed " + c.status() + c.driveLabel());
            wrench(h, BREECH, true);
            wrench(h, WALL, true);
            wrench(h, CONSOLE, true);
            h.assertTrue(c.isFormed() && h.getBlockState(BREECH).is(PacerBlocks.DROP_BREECH.get())
                    && h.getBlockState(WALL).is(PacerBlocks.CAVITY_LINER.get())
                    && h.getBlockState(CONSOLE).is(PacerBlocks.PACER_CONSOLE.get()), "Live wrench dismantled chamber");
        });
        h.runAfterDelay(230, () -> {
            h.assertTrue(!c.shouldCloseValve() && c.hotSalt() == 4000 && c.gas() == 250 && c.isPulsing(),
                    "Hold/reopen interlock or heat balance " + c.status());
            h.setBlock(reverse, Blocks.AIR);
        });
        h.runAfterDelay(285, () -> {
            h.assertTrue(c.manual() && !c.isPulsing() && c.hotSalt() == 4000 && c.coldSalt() == 0 && c.gas() == 250,
                    "Expected exactly one completed manual pulse");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 240)
    public static void pacerStandaloneDropBreechDestroysBlocks(GameTestHelper h) {
        BlockPos breech = new BlockPos(10, 16, 10);
        BlockPos floor = new BlockPos(10, 7, 10);
        for (int x = 5; x <= 15; x++)
            for (int z = 5; z <= 15; z++)
                h.setBlock(new BlockPos(x, 7, z), Math.abs(x - 10) <= 1 && Math.abs(z - 10) <= 1
                        ? PacerBlocks.CAVITY_LINER.get() : Blocks.STONE);
        h.setBlock(floor.east(2).above(), Blocks.STONE); // unobstructed stone wall within 6.0 blast radius
        h.setBlock(breech, PacerBlocks.DROP_BREECH.get());
        h.setBlock(breech.above(), Blocks.REDSTONE_BLOCK);
        var cap = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(breech), Direction.UP);
        h.assertTrue(cap != null, "Standalone breech exposed no UP item handler");
        h.assertTrue(cap.insertItem(0, ModItems.STANDARD_PULSE_CHARGE.asStack(2), false).isEmpty(),
                "Standalone breech rejected pulse charges");
        PacerPortBlockEntity port = h.getBlockEntity(breech);
        h.runAfterDelay(4, () -> {
            reload(h, port);
            h.assertTrue(cap.getStackInSlot(0).getCount() == 2, "Held redstone or reload fired standalone breech");
            h.setBlock(breech.above(), Blocks.AIR);
        });
        h.runAfterDelay(8, () -> h.setBlock(breech.above(), Blocks.REDSTONE_BLOCK));
        h.runAfterDelay(35, () -> {
            h.assertTrue(h.getBlockState(breech).is(PacerBlocks.DROP_BREECH.get())
                    && cap.getStackInSlot(0).getCount() == 1,
                    "Standalone breech did not retain remaining charge (count=" + cap.getStackInSlot(0).getCount() + ")");
            h.assertTrue(h.getBlockState(floor).isAir(), "Standard pulse charge failed to break Cavity Liner");
            h.assertTrue(h.getBlockState(floor.east(1)).isAir(), "Standard pulse charge failed to break adjacent Cavity Liner");
            h.assertTrue(h.getBlockState(floor.east(2).above()).isAir(),
                    "Standard pulse charge failed to break surrounding stone");
            // Rebuild floor and verify live High-Yield Capsule creates a wider destructive blast (power 12).
            h.setBlock(breech.above(), Blocks.AIR);
            cap.extractItem(0, 16, false);
            h.setBlock(floor, Blocks.STONE);
            h.setBlock(floor.east(4).above(), Blocks.STONE);
            cap.insertItem(0, ModItems.HIGH_YIELD_FUSION_CAPSULE.asStack(1), false);
        });
        h.runAfterDelay(39, () -> h.setBlock(breech.above(), Blocks.REDSTONE_BLOCK));
        h.runAfterDelay(69, () -> {
            h.assertTrue(h.getBlockState(floor).isAir() && h.getBlockState(floor.east(4).above()).isAir(),
                    "High-Yield Capsule did not produce wide destructive blast");
            // Also verify close-range self-destruction of the Drop Breech block itself (6F override).
            BlockPos lowBreech = new BlockPos(10, 9, 10);
            h.setBlock(floor, Blocks.STONE);
            h.setBlock(lowBreech, PacerBlocks.DROP_BREECH.get());
            var lowCap = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(lowBreech), Direction.UP);
            lowCap.insertItem(0, ModItems.STANDARD_PULSE_CHARGE.asStack(1), false);
        });
        h.runAfterDelay(73, () -> h.setBlock(new BlockPos(10, 10, 10), Blocks.REDSTONE_BLOCK));
        h.runAfterDelay(96, () -> {
            h.assertTrue(!h.getBlockState(new BlockPos(10, 9, 10)).is(PacerBlocks.DROP_BREECH.get()),
                    "Close-range blast did not destroy the Drop Breech itself");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 100, batch = "configToggle")
    public static void pacerStandaloneDropBreechRespectsConfig(GameTestHelper h) {
        BlockPos breech = new BlockPos(10, 16, 10);
        BlockPos floor = new BlockPos(10, 7, 10);
        h.setBlock(floor, PacerBlocks.CAVITY_LINER.get());
        h.setBlock(breech, PacerBlocks.DROP_BREECH.get());
        var cap = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(breech), Direction.UP);
        cap.insertItem(0, ModItems.HIGH_YIELD_FUSION_CAPSULE.asStack(1), false);
        boolean previous = ModConfig.pacerDestructiveFailures();
        h.runAfterDelay(4, () -> {
            ModConfig.PACER_DESTRUCTIVE_FAILURES.set(false);
            h.setBlock(breech.above(), Blocks.REDSTONE_BLOCK);
        });
        h.runAfterDelay(35, () -> {
            try {
                h.assertTrue(cap.getStackInSlot(0).isEmpty(), "Capsule did not deploy");
                h.assertTrue(h.getBlockState(floor).is(PacerBlocks.CAVITY_LINER.get()),
                        "destructiveFailures=false still broke block");
            } finally {
                ModConfig.PACER_DESTRUCTIVE_FAILURES.set(previous);
            }
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 100)
    public static void pacerStandaloneBreechTransfersToConsole(GameTestHelper h) {
        h.setBlock(BREECH, PacerBlocks.DROP_BREECH.get());
        var cap = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(BREECH), Direction.UP);
        h.assertTrue(cap != null && cap.insertItem(0, ModItems.STANDARD_PULSE_CHARGE.asStack(2), false).isEmpty(),
                "Could not preload unlinked Drop Breech");
        // Build the rest of the 7×7×7 chamber around the preloaded Drop Breech without overwriting it.
        var c = build(h, 3);
        h.runAfterDelay(10, () -> {
            h.assertTrue(c.isFormed() && c.chargeCount() == 2,
                    "Linking breech did not transfer local charges into console (got " + c.chargeCount() + ")");
            PacerPortBlockEntity port = h.getBlockEntity(BREECH);
            h.assertTrue(port.getStackInSlot(0).getCount() == 2, "Port did not report transferred console stack");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 140)
    public static void pacerManualEarlyBreechPulseDetonates(GameTestHelper h) {
        var c = build(h, 3);
        h.runAfterDelay(4, () -> {
            h.assertTrue(c.isFormed(), "Chamber did not form");
            load(h, 0, 1);
            wrench(h, CONSOLE, false);
            wrench(h, CONSOLE, false);
            h.assertTrue(c.manual(), "Did not enter Manual mode");
        });
        h.runAfterDelay(8, () -> h.setBlock(BREECH.above(), Blocks.REDSTONE_BLOCK));
        h.runAfterDelay(35, () -> {
            h.assertTrue(!c.manual() && c.chargeCount() == 0,
                    "Early Manual breech pulse did not cancel to Standby and consume charge");
            h.assertTrue(!h.getBlockState(CENTER.below(3)).is(PacerBlocks.SUMP_DRAIN.get())
                    || !h.getBlockState(VALVE).is(PacerBlocks.BLAST_VALVE.get()),
                    "Early Manual breech pulse did not destroy chamber floor/valve");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void pacerStandaloneBreechBreaksOnRemove(GameTestHelper h) {
        BlockPos p = new BlockPos(2, 2, 2);
        h.setBlock(p, PacerBlocks.DROP_BREECH.get());
        var cap = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(p), Direction.UP);
        h.assertTrue(cap != null && cap.insertItem(0, ModItems.STANDARD_PULSE_CHARGE.asStack(1), false).isEmpty(),
                "Could not load unlinked breech");
        h.setBlock(p, Blocks.AIR);
        h.assertItemEntityPresent(ModItems.STANDARD_PULSE_CHARGE.get(), p, 2.0);
        h.succeed();
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 220)
    public static void pacerStalledDriveAndCancellation(GameTestHelper h) {
        var c = build(h, 3);
        controlDrive(h);
        h.runAfterDelay(35, () -> {
            load(h, 4000, 1);
            h.useBlock(CONSOLE.north());
        });
        h.runAfterDelay(46, () -> h.setBlock(VALVE.below().west(2), Blocks.AIR));
        h.runAfterDelay(100, () -> {
            var port = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(BREECH), Direction.UP);
            h.assertTrue(c.shouldCloseValve() && c.chargeCount() == 1 && port.extractItem(0, 1, false).isEmpty()
                    && c.coldSalt() == 4000 && c.hotSalt() == 0, "Unpowered valve released a charge");
            reload(h, c);
        });
        h.runAfterDelay(135, () -> {
            h.useBlock(CONSOLE.north());
            wrench(h, CONSOLE, true);
            h.assertTrue(!c.shouldCloseValve() && !c.isPulsing() && !c.automatic() && c.chargeCount() == 1
                    && c.isFormed() && c.coldSalt() == 4000 && h.getBlockState(CONSOLE).is(PacerBlocks.PACER_CONSOLE.get()),
                    "Cancellation lost salt or charge");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 180)
    public static void pacerLegacySprayAlreadyPaid(GameTestHelper h) {
        var c = build(h, 3);
        h.runAfterDelay(5, () -> {
            load(h, 4000, 1);
            h.useBlock(CONSOLE);
        });
        h.runAfterDelay(12, () -> {
            var registries = h.getLevel().registryAccess();
            var tag = c.saveWithFullMetadata(registries);
            h.assertTrue(c.phase() == PacerConsoleBlockEntity.Phase.SPRAYING, "Fixture never entered spray");
            // 0.1.0 removed the item at spray start. No new control tags existed.
            for (String key : new String[]{"PendingCharge", "Manual", "RequiresDrive", "Charges"}) tag.remove(key);
            c.loadWithComponents(tag, registries);
            for (var pos : new BlockPos[]{VALVE, BREECH}) {
                PacerPortBlockEntity port = h.getBlockEntity(pos);
                var data = port.saveWithFullMetadata(registries);
                h.assertTrue("modernindustry:pacer_port".equals(data.getString("id"))
                        && BlockEntity.loadStatic(h.absolutePos(pos), h.getBlockState(pos), data, registries)
                        instanceof PacerPortBlockEntity, "Legacy port type rejected");
            }
        });
        h.runAfterDelay(135, () -> {
            h.assertTrue(c.automatic() && c.isFormed() && c.hotSalt() == 4000 && c.gas() == 250
                    && c.chargeCount() == 0, "Pre-upgrade charge was lost or paid twice");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 640)
    public static void pacerNativeArmLoadsThroughRoofChute(GameTestHelper h) {
        var console = build(h, 3);
        BlockPos chute = BREECH.above(), armPos = chute.west(2), depotPos = armPos.north(2), cog = armPos.south();
        h.setBlock(chute, AllBlocks.CHUTE.get());
        h.setBlock(armPos, AllBlocks.MECHANICAL_ARM.get());
        h.setBlock(depotPos, AllBlocks.DEPOT.get());
        h.setBlock(cog, AllBlocks.COGWHEEL.get().defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        ArmBlockEntity arm = h.getBlockEntity(armPos);
        DepotBlockEntity depot = h.getBlockEntity(depotPos);
        var level = h.getLevel();
        var from = ArmInteractionPoint.create(level, h.absolutePos(depotPos), h.getBlockState(depotPos));
        var to = ArmInteractionPoint.create(level, h.absolutePos(chute), h.getBlockState(chute));
        h.assertTrue(from != null && to != null, "Missing Create arm point");
        from.cycleMode();
        // Configure the same relative points as a player placing a programmed arm, before the first tick.
        var points = new ListTag();
        points.add(from.serialize(arm.getBlockPos()));
        points.add(to.serialize(arm.getBlockPos()));
        var tag = arm.saveWithFullMetadata(level.registryAccess());
        tag.put("InteractionPoints", points);
        arm.loadWithComponents(tag, level.registryAccess());
        depot.setHeldItem(new ItemStack(ModItems.STANDARD_PULSE_CHARGE.get()));
        h.runAfterDelay(10, () -> h.setBlock(cog.above(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.DOWN)));
        h.succeedWhen(() -> h.assertTrue(console.isFormed() && console.chargeCount() == 1
                && depot.getHeldItem().isEmpty() && arm.getSpeed() != 0, "Waiting for Create arm and Chute"));
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 160)
    public static void pacerFunnelAndDeployer(GameTestHelper h) {
        var console = build(h, 3);
        BlockPos chute = BREECH.above(), funnel = chute.east(), armPos = chute.west(2);
        h.setBlock(chute, AllBlocks.CHUTE.get());
        h.setBlock(armPos, AllBlocks.MECHANICAL_ARM.get());
        h.setBlock(funnel, AllBlocks.BRASS_FUNNEL.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST).setValue(FunnelBlock.EXTRACTING, false));
        h.runAfterDelay(20, () -> {
            ArmBlockEntity arm = h.getBlockEntity(armPos);
            var point = ArmInteractionPoint.create(h.getLevel(), h.absolutePos(funnel), h.getBlockState(funnel));
            var charge = new ItemStack(ModItems.STANDARD_PULSE_CHARGE.get());
            h.assertTrue(point != null && point.insert(arm, charge.copy(), true).isEmpty()
                    && point.insert(arm, charge.copy(), false).isEmpty(), "Funnel refused Chute input");
        });
        h.runAfterDelay(75, () -> {
            h.assertTrue(console.chargeCount() == 1 && console.isFormed(), "Funnel lost or duplicated a charge");
            h.setBlock(chute, Blocks.AIR);
            var deployer = new DeployerFakePlayer(h.getLevel(), UUID.randomUUID());
            deployer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.STANDARD_PULSE_CHARGE.get()));
            h.useBlock(BREECH, deployer);
            h.useBlock(BREECH, deployer);
            h.assertTrue(console.chargeCount() == 2 && deployer.getMainHandItem().isEmpty(), "Deployer unloaded magazine");
            deployer.setShiftKeyDown(true);
            h.useBlock(CONSOLE, deployer);
            h.assertTrue(!console.armed(), "Deployer armed destructive override");
            deployer.setShiftKeyDown(false);
            h.useBlock(CONSOLE, deployer);
            h.assertTrue(console.automatic(), "Deployer could not enable assisted operation");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 140)
    public static void pacerBackingAndBrokenLiner(GameTestHelper h) {
        var c = build(h, 3);
        h.runAfterDelay(3, () -> {
            h.assertTrue(c.isFormed() && c.batchSize() == 4000
                    && h.getBlockState(WALL).getValue(PacerPartBlock.ASSEMBLED), "Bare shell did not lock");
            back(h, Blocks.GRAY_CONCRETE);
        });
        h.runAfterDelay(30, () -> {
            h.assertTrue(c.batchSize() == 4600, "Gray concrete backing missing");
            back(h, Blocks.LIGHT_BLUE_CONCRETE);
        });
        h.runAfterDelay(45, () -> {
            h.assertTrue(c.batchSize() == 4600, "Colored vanilla concrete backing missing");
            back(h, PacerBlocks.ROCK_SALT.get());
        });
        h.runAfterDelay(70, () -> {
            h.assertTrue(c.batchSize() == 5400, "Rock salt backing missing");
            h.setBlock(WALL, Blocks.AIR);
        });
        // Wait more than two scans. Discovery must not start counting the backing as a deeper wall.
        h.runAfterDelay(125, () -> {
            h.assertTrue(!c.isFormed() && !h.getBlockState(WALL.east()).getValue(PacerPartBlock.ASSEMBLED)
                    && c.problemPosition().equals(h.absolutePos(WALL)),
                    "Missing wall diagnostic. Console reports " + c.status().getString());
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall")
    public static void pacerLargestAndSecondOwner(GameTestHelper h) {
        var c = build(h, 7);
        h.runAfterDelay(5, () -> {
            h.assertTrue(c.isFormed() && c.batchSize() == 8000, "Maximum chamber failed");
            h.setBlock(CENTER.south(7), PacerBlocks.PACER_CONSOLE.get().defaultBlockState()
                    .setValue(PacerConsoleBlock.FACING, Direction.SOUTH));
        });
        h.runAfterDelay(30, () -> {
            PacerConsoleBlockEntity other = h.getBlockEntity(CENTER.south(7));
            h.assertTrue(!c.isFormed() && !other.isFormed(), "Two owners accepted");
            h.succeed();
        });
    }

    private static IFluidHandler fluid(GameTestHelper h, BlockPos p, Direction side) {
        return h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(p), side);
    }

    private static void load(GameTestHelper h, int salt, int count) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.STANDARD_PULSE_CHARGE.get(), count));
        h.useBlock(BREECH, player);
        h.assertTrue(player.getMainHandItem().isEmpty(), "Breech did not accept manual charges");
        if (salt > 0) {
            var input = fluid(h, SPRAY, Direction.EAST);
            h.assertTrue(input.fill(new FluidStack((Fluid) ModFluids.MOLTEN_SALT.getSource(), salt),
                    FluidAction.EXECUTE) == salt, "Salt input rejected");
        }
    }

    private static void reload(GameTestHelper h, BlockEntity c) {
        var reg = h.getLevel().registryAccess();
        c.loadWithComponents(c.saveWithFullMetadata(reg), reg);
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 280)
    public static void pacerReservedDropReloadAndValve(GameTestHelper h) {
        var c = build(h, 3);
        h.runAfterDelay(3, () -> {
            h.assertTrue(fluid(h, SPRAY, Direction.WEST) == null && fluid(h, VALVE.above(), Direction.DOWN) == null
                    && fluid(h, VALVE, Direction.NORTH) == null, "Bypass port exposed");
            load(h, 8000, 2);
            h.useBlock(CONSOLE);
        });
        var outlet = fluid(h, VALVE, Direction.DOWN);
        h.runAfterDelay(44, () -> {
            PacerPortBlockEntity b = h.getBlockEntity(BREECH);
            PacerPortBlockEntity v = h.getBlockEntity(VALVE);
            h.assertTrue(b.dropProgress(0) > 0 && v.openProgress(0) == 0, "Drop or shutter timing");
            reload(h, c);
        });
        h.runAfterDelay(70, () -> {
            h.assertTrue(c.hotSalt() == 8000 && c.gas() == 250 && c.coldSalt() == 0
                    && outlet.drain(500, FluidAction.EXECUTE).isEmpty(), "Valve opened during hold or bad yield");
            reload(h, c);
        });
        h.runAfterDelay(140, () -> {
            h.assertTrue(outlet.drain(500, FluidAction.SIMULATE).getAmount() == 500 && c.hotSalt() == 8000
                    && outlet.drain(500, FluidAction.EXECUTE).getAmount() == 500, "Outlet failed to resume");
        });
        h.runAfterDelay(265, () -> {
            h.assertTrue(c.hotSalt() > 0 && c.gas() >= 250 && c.coldSalt() + c.hotSalt() == 7500,
                    "Thermal loop lost salt mass across reload/reheat: cold=" + c.coldSalt() + " hot=" + c.hotSalt());
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 180)
    public static void pacerAccessibleScrubber(GameTestHelper h) {
        var c = build(h, 3);
        BlockPos port = CONSOLE.north();
        h.setBlock(port, PacerBlocks.GAS_SCRUBBER.get().defaultBlockState()
                .setValue(GasScrubberBlock.FACING, Direction.SOUTH));
        h.setBlock(port.east(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST));
        h.runAfterDelay(4, () -> {
            load(h, 4000, 1);
            h.useBlock(port);
        });
        h.runAfterDelay(170, () -> {
            GasScrubberBlockEntity scrubber = h.getBlockEntity(port);
            h.assertTrue(c.gas() == 0 && scrubber.getGasAmount() == 250 && c.hotSalt() == 4000,
                    "Sealed scrubber lost gas or blocked the controls");
            var flange = fluid(h, HEAD, Direction.WEST);
            var filter = new FluidStack((Fluid) ModFluids.VENT_GAS.getSource(), 250);
            h.assertTrue(flange.getFluidInTank(2).getAmount() == 250
                    && flange.drain(filter, FluidAction.SIMULATE).getAmount() == 250 && scrubber.getGasAmount() == 250
                    && flange.drain(filter, FluidAction.EXECUTE).getAmount() == 250 && scrubber.getGasAmount() == 0
                    && flange.drain(filter, FluidAction.EXECUTE).isEmpty(), "Wellhead duplicated scrubber gas");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall")
    public static void pacerNoUnarmedOrRestoredOverride(GameTestHelper h) {
        var c = build(h, 3);
        h.runAfterDelay(3, () -> {
            load(h, 0, 1);
            Player ordinary = h.makeMockPlayer(GameType.SURVIVAL);
            ordinary.setShiftKeyDown(true);
            h.useBlock(CONSOLE, ordinary);
            h.setBlock(BREECH.above(), Blocks.REDSTONE_BLOCK);
        });
        h.runAfterDelay(10, () -> {
            h.assertTrue(c.isFormed() && !c.isPulsing(), "Unprivileged override accepted");
            h.setBlock(BREECH.above(), Blocks.AIR);
            h.useBlock(CONSOLE, operator(h));
            reload(h, c);
            h.setBlock(BREECH.above(), Blocks.REDSTONE_BLOCK);
        });
        h.runAfterDelay(80, () -> {
            h.assertTrue(c.isFormed() && !c.isPulsing() && c.chargeCount() == 1, "Reload fired a stale override");
            h.succeed();
        });
    }

    private static Player operator(GameTestHelper h) {
        Player player = new Player(h.getLevel(), BlockPos.ZERO, 0, new GameProfile(UUID.randomUUID(), "pacer")) {
            public boolean isSpectator() { return false; }
            public boolean isCreative() { return true; }
            public boolean hasPermissions(int level) { return level <= 2; }
        };
        player.setShiftKeyDown(true);
        return player;
    }

    @GameTest(template = "pacer_hall")
    public static void pacerDryFire(GameTestHelper h) {
        var c = build(h, 3);
        h.runAfterDelay(3, () -> {
            load(h, 0, 2);
            h.useBlock(CONSOLE, operator(h));
            h.setBlock(BREECH.above(), Blocks.REDSTONE_BLOCK);
        });
        h.runAfterDelay(80, () -> {
            h.assertTrue(!c.isFormed() && c.chargeCount() == 1 && c.hotSalt() == 0
                    && h.getBlockState(WALL).isAir(), "Dry override did not rupture the liner exactly once");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall")
    public static void pacerBrokenValve(GameTestHelper h) {
        var c = build(h, 3);
        h.runAfterDelay(3, () -> {
            load(h, 4000, 1);
            h.useBlock(CONSOLE);
        });
        h.runAfterDelay(40, () -> h.setBlock(VALVE, Blocks.AIR));
        h.runAfterDelay(80, () -> {
            h.assertTrue(!c.isFormed() && c.hotSalt() == 0 && c.coldSalt() == 4000
                    && h.getBlockState(CENTER.below(3)).isAir(), "Missing valve did not vent through sump");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 220)
    public static void pacerPumpAtSealedOutlet(GameTestHelper h) {
        var c = build(h, 3);
        BlockPos pump = VALVE.below();
        h.setBlock(pump.below(), AllBlocks.FLUID_TANK.get());
        h.setBlock(pump, AllBlocks.MECHANICAL_PUMP.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.DOWN));
        h.setBlock(pump.east(), AllBlocks.COGWHEEL.get().defaultBlockState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        h.setBlock(pump.east().below(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.UP));
        FluidTankBlockEntity receiver = h.getBlockEntity(pump.below());
        h.runAfterDelay(4, () -> {
            load(h, 4000, 1);
            h.useBlock(CONSOLE);
        });
        h.runAfterDelay(90, () -> h.assertTrue(c.hotSalt() == 4000 && receiver.getTankInventory().isEmpty(),
                "Create pump drew salt through a latched valve"));
        h.runAfterDelay(205, () -> {
            int amount = receiver.getTankInventory().getFluidAmount();
            h.assertTrue(amount > 0 && c.hotSalt() + amount == 4000, "Create pump failed to resume. Tank "
                    + amount + ", sump " + c.hotSalt());
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 160)
    public static void pacerCapsuleAndPressureInterlock(GameTestHelper h) {
        var c = build(h, 3);
        h.runAfterDelay(4, () -> {
            IItemHandler loader = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
                    h.absolutePos(BREECH), Direction.UP);
            var capsule = new ItemStack(ModItems.HIGH_YIELD_FUSION_CAPSULE.get());
            h.assertTrue(loader != null && loader.insertItem(0, capsule, true).isEmpty()
                    && c.chargeCount() == 0 && loader.insertItem(0, capsule, false).isEmpty()
                    && c.batchSize() == 10_000, "Could not load a capsule from above");
            var input = fluid(h, SPRAY, Direction.EAST);
            input.fill(new FluidStack((Fluid) ModFluids.MOLTEN_SALT.getSource(), 3999), FluidAction.EXECUTE);
            h.useBlock(CONSOLE);
        });
        h.runAfterDelay(15, () -> {
            h.assertTrue(!c.isPulsing() && c.chargeCount() == 1, "Short salt supply consumed a capsule");
            var reg = h.getLevel().registryAccess();
            var tag = c.saveWithFullMetadata(reg);
            tag.putInt("Pressure", PacerConsoleBlockEntity.gasCapacity() - 499);
            tag.putInt("Cold", 10_000);
            c.loadWithComponents(tag, reg);
        });
        h.runAfterDelay(25, () -> {
            h.assertTrue(!c.isPulsing() && c.chargeCount() == 1, "Pressure interlock failed");
            var reg = h.getLevel().registryAccess();
            var tag = c.saveWithFullMetadata(reg);
            tag.putInt("Pressure", PacerConsoleBlockEntity.gasCapacity() - 500);
            c.loadWithComponents(tag, reg);
        });
        h.runAfterDelay(100, () -> {
            h.assertTrue(c.chargeCount() == 0 && c.hotSalt() == 10_000 && c.gas() == PacerConsoleBlockEntity.gasCapacity()
                    && c.coldSalt() == 0 && c.heatStore() > 0, "High yield did not preserve the exact batch and cavity heat");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall")
    public static void pacerDisabledDamage(GameTestHelper h) {
        var c = build(h, 3);
        h.runAfterDelay(5, () -> {
            load(h, 0, 1);
            h.useBlock(CONSOLE, operator(h));
            h.setBlock(BREECH.above(), Blocks.REDSTONE_BLOCK);
            // Do not leak a modified server setting across ticks or into neighboring tests.
            boolean enabled = ModConfig.pacerDestructiveFailures();
            try {
                ModConfig.PACER_DESTRUCTIVE_FAILURES.set(false);
                for (int i = 0; i < 80; i++) {
                    c.tick();
                    h.assertTrue(h.getBlockState(WALL).getValue(PacerPartBlock.ASSEMBLED),
                            "A protected dry fire rewrote a sealed panel");
                }
            } finally {
                ModConfig.PACER_DESTRUCTIVE_FAILURES.set(enabled);
            }
            h.assertTrue(c.isFormed() && c.hotSalt() == 0 && c.chargeCount() == 0
                    && h.getBlockState(WALL).is(PacerBlocks.CAVITY_LINER.get())
                    && h.getBlockState(VALVE).is(PacerBlocks.BLAST_VALVE.get()), "Disabled failures damaged the plant");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall")
    public static void pacerWallBreachDuringDrop(GameTestHelper h) {
        var c = build(h, 3);
        h.runAfterDelay(3, () -> {
            load(h, 4000, 1);
            h.useBlock(CONSOLE);
        });
        h.runAfterDelay(40, () -> h.setBlock(CENTER.west(3), Blocks.AIR));
        h.runAfterDelay(65, () -> {
            h.assertTrue(!c.isFormed() && !c.automatic() && c.hotSalt() == 0 && c.coldSalt() == 4000
                    && h.getBlockState(WALL).isAir(), "Mid-drop wall breach did not trip containment");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall")
    public static void pacerUnloadedBoundary(GameTestHelper h) {
        var level = h.getLevel();
        var p = h.absolutePos(CONSOLE);
        int x = p.getX() >> 4;
        int z = p.getZ() >> 4;
        for (int i = x; i < x + 256; i++) {
            if (level.hasChunk(i + 1, z)) continue;
            BlockPos console = new BlockPos((i << 4) + 15, p.getY(), (z << 4) + 5);
            var scan = CavityValidator.scanBorehole(level, console.east());
            h.assertTrue(scan.issue().equals("unloaded") && !level.hasChunk(i + 1, z),
                    "A missing chunk was loaded or treated as a breach");
            h.succeed();
            return;
        }
        h.fail("No unloaded boundary within 256 chunks");
    }

    @GameTest(template = "pacer_hall")
    public static void pacerLostConsoleClosesCachedPorts(GameTestHelper h) {
        var c = build(h, 3);
        h.runAfterDelay(4, () -> {
            load(h, 4000, 1);
            var reg = h.getLevel().registryAccess();
            var tag = c.saveWithFullMetadata(reg);
            tag.putInt("Hot", 4000);
            c.loadWithComponents(tag, reg);
            h.assertTrue(fluid(h, VALVE, Direction.DOWN).drain(500, FluidAction.SIMULATE).isEmpty(),
                    "Outlet opened before revalidation");
        });
        h.runAfterDelay(7, () -> {
            IFluidHandler input = fluid(h, SPRAY, Direction.EAST);
            IFluidHandler output = fluid(h, VALVE, Direction.DOWN);
            h.assertTrue(output.drain(500, FluidAction.SIMULATE).getAmount() == 500, "Outlet setup");
            h.setBlock(CONSOLE, Blocks.AIR);
            h.assertTrue(output.drain(500, FluidAction.EXECUTE).isEmpty()
                    && input.fill(new FluidStack((Fluid) ModFluids.MOLTEN_SALT.getSource(), 1), FluidAction.EXECUTE) == 0
                    && !h.getBlockState(WALL).getValue(PacerPartBlock.ASSEMBLED), "Removed owner retained control");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall")
    public static void pacerDeferredPanelsRespectNewOwner(GameTestHelper h) {
        BlockPos old = new BlockPos(2, 2, 2);
        BlockPos claimed = old.above();
        BlockPos other = old.east(17);
        BlockPos changed = old.above(8);
        var plate = PacerBlocks.CAVITY_LINER.get().defaultBlockState().setValue(PacerPartBlock.ASSEMBLED, true);
        h.setBlock(old, plate);
        h.setBlock(claimed, PacerBlocks.ARMORED_VIEWPORT.get().defaultBlockState()
                .setValue(PacerPartBlock.ASSEMBLED, true));
        h.setBlock(other, plate);
        h.setBlock(changed, Blocks.OBSIDIAN);
        var queue = new PacerPanelCleanup();
        for (BlockPos p : new BlockPos[]{old, claimed, other, changed}) queue.defer(h.absolutePos(p));

        // Leave the actual GameTest chunks ticketed. Replay a save and the two independent
        // chunk arrivals through the same scheduler the server invokes after promotion.
        var level = h.getLevel();
        var registry = level.registryAccess();
        var restored = PacerPanelCleanup.load(queue.save(new CompoundTag(), registry), registry);
        restored.chunkLoaded(new ChunkPos(h.absolutePos(old)));
        BlockPos min = h.absolutePos(claimed);
        restored.claim(new CavityValidator.Bounds(min, min.offset(6, 6, 6)));
        restored.process(level);
        h.assertTrue(!h.getBlockState(old).getValue(PacerPartBlock.ASSEMBLED)
                && h.getBlockState(claimed).getValue(PacerPartBlock.ASSEMBLED)
                && h.getBlockState(changed).is(Blocks.OBSIDIAN)
                && h.getBlockState(other).getValue(PacerPartBlock.ASSEMBLED),
                "Deferred cleanup missed a panel or touched a replacement or another chunk");
        restored.chunkLoaded(new ChunkPos(h.absolutePos(other)));
        restored.process(level);
        h.assertTrue(!h.getBlockState(other).getValue(PacerPartBlock.ASSEMBLED)
                && restored.save(new CompoundTag(), registry).getLongArray("Panels").length == 0,
                "The second chunk did not consume its pending cleanup");
        h.succeed();
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 230)
    public static void pacerSecondEdgeDuringHold(GameTestHelper h) {
        var c = build(h, 3);
        controlDrive(h);
        var face = CONSOLE.north();
        var trigger = face.below();
        var reverse = VALVE.below().west().north();
        h.runAfterDelay(35, () -> {
            load(h, 8000, 2);
            wrench(h, face, false);
            wrench(h, face, false);
        });
        h.runAfterDelay(45, () -> h.setBlock(trigger, Blocks.REDSTONE_BLOCK));
        h.runAfterDelay(48, () -> h.setBlock(trigger, Blocks.AIR));
        h.runAfterDelay(70, () -> h.setBlock(reverse, Blocks.REDSTONE_BLOCK));
        h.runAfterDelay(95, () -> {
            h.assertTrue(c.manual() && c.status().equals(
                    net.minecraft.network.chat.Component.translatable("modernindustry.pacer.release")),
                    "First pulse did not reach sealed state " + c.status());
            h.setBlock(BREECH.above(), Blocks.REDSTONE_BLOCK);
        });
        h.runAfterDelay(100, () -> h.setBlock(BREECH.above(), Blocks.AIR));
        h.runAfterDelay(125, () -> {
            h.assertTrue(c.phase() == PacerConsoleBlockEntity.Phase.HOLDING_VALVES
                    && c.chargeCount() == 1 && c.hotSalt() == 8000 && c.gas() == 250, "Invalid hold fixture " + c.phase());
            h.setBlock(BREECH.above(), Blocks.REDSTONE_BLOCK);
        });
        h.runAfterDelay(129, () -> {
            PacerPortBlockEntity port = h.getBlockEntity(BREECH);
            h.assertTrue(c.manual() && c.chargeCount() == 1 && c.shouldCloseValve() && port.dropProgress(0) < 0,
                    "Second edge during hold: charges=" + c.chargeCount() + " manual=" + c.manual()
                    + " phase=" + c.phase() + " falling=" + port.dropProgress(0));
            h.setBlock(BREECH.above(), Blocks.AIR);
        });
        h.runAfterDelay(172, () -> h.setBlock(reverse, Blocks.AIR));
        h.runAfterDelay(213, () -> {
            h.assertTrue(c.isFormed() && c.manual() && c.chargeCount() == 1
                    && c.hotSalt() == 8000 && c.coldSalt() == 0 && c.gas() == 250, "Repeated manual release");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 70)
    public static void pacerStandaloneReloadInFlight(GameTestHelper h) {
        var pos = new BlockPos(10, 17, 10);
        var floor = pos.below(11);
        h.setBlock(floor, Blocks.STONE);
        h.setBlock(pos, PacerBlocks.DROP_BREECH.get());
        PacerPortBlockEntity be = h.getBlockEntity(pos);
        h.assertTrue(be.insertItem(0, ModItems.STANDARD_PULSE_CHARGE.asStack(2), false).isEmpty(), "Load failed");
        h.runAfterDelay(5, () -> h.setBlock(pos.above(), Blocks.REDSTONE_BLOCK));
        h.runAfterDelay(10, () -> {
            h.assertTrue(be.dropProgress(0) > 0 && be.dropDistance() == 11, "Unexpected drop distance");
            reload(h, be);
        });
        h.runAfterDelay(40, () -> {
            h.assertTrue(h.getBlockState(floor).isAir() && be.getStackInSlot(0).getCount() == 1
                    && be.dropProgress(0) < 0, "In-flight reload lost or repeated a drop");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void pacerRemovedHatchRejectsCachedInput(GameTestHelper h) {
        var pos = new BlockPos(2, 2, 2);
        h.setBlock(pos, PacerBlocks.DROP_BREECH.get());
        var cap = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(pos), Direction.UP);
        h.assertTrue(cap != null, "Missing input");
        h.setBlock(pos, Blocks.AIR);
        h.assertTrue(cap.insertItem(0, ModItems.STANDARD_PULSE_CHARGE.asStack(), false).getCount() == 1,
                "Removed Drop Breech swallowed a charge through the cached handler");
        h.succeed();
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 40)
    public static void pacerUnloadedBreechOwner(GameTestHelper h) {
        h.setBlock(BREECH, PacerBlocks.DROP_BREECH.get());
        PacerPortBlockEntity port = h.getBlockEntity(BREECH);
        var level = h.getLevel();
        var owner = port.getBlockPos().east(4096);
        h.assertTrue(!level.isLoaded(owner), "Test owner unexpectedly loaded");
        var tag = port.saveWithFullMetadata(level.registryAccess());
        tag.putLong("Owner", owner.asLong());
        port.loadWithComponents(tag, level.registryAccess());
        h.runAfterDelay(4, () -> {
            var returned = port.insertItem(0, ModItems.STANDARD_PULSE_CHARGE.asStack(), false);
            h.setBlock(BREECH.above(), Blocks.REDSTONE_BLOCK);
            h.runAfterDelay(3, () -> {
                h.assertTrue(!level.isLoaded(owner) && returned.getCount() == 1 && port.dropProgress(0) < 0,
                        "Unloaded owner treated as standalone: returned=" + returned.getCount() + " falling=" + port.dropProgress(0));
                h.succeed();
            });
        });
    }
}
