package com.zet.modernindustry.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.machine.IndustrialMachineBlock;
import com.zet.modernindustry.machine.IndustrialMachineBlockEntity.MachineStatus;
import com.zet.modernindustry.machine.hydraulicpress.HydraulicPressBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public class DepotPressGameTests {
    private static final BlockPos DEPOT = new BlockPos(2, 1, 2);
    private static final BlockPos PRESS = DEPOT.above(2);

    private static HydraulicPressBlockEntity place(GameTestHelper h) {
        h.setBlock(DEPOT, AllBlocks.DEPOT.get().defaultBlockState());
        h.setBlock(PRESS, ModBlocks.HYDRAULIC_PRESS.get().defaultBlockState()
                .setValue(IndustrialMachineBlock.FACING, Direction.NORTH)
                .setValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS, Direction.Axis.X));
        return h.getBlockEntity(PRESS);
    }

    private static void power(GameTestHelper h) {
        h.setBlock(PRESS.east(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST));
    }

    private static void insert(GameTestHelper h, Player player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var pos = h.absolutePos(DEPOT);
        h.useBlock(DEPOT, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        h.assertTrue(player.getMainHandItem().isEmpty(), "Manual placement on top of Depot failed");
    }

    @GameTest(template = "empty", timeoutTicks = 220)
    public static void depotPlainIronAndCopperWithWater(GameTestHelper h) {
        var press = place(h);
        power(h);
        DepotBlockEntity depot = h.getBlockEntity(DEPOT);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        h.useBlock(PRESS, player);
        insert(h, player, new ItemStack(Items.IRON_INGOT));
        h.runAfterDelay(90, () -> {
            h.assertTrue(depot.getHeldItem().is(AllItems.IRON_SHEET.get())
                    && press.getInputTank(0).getFluidAmount() == 900,
                    "Water press did not flatten an iron ingot on the Depot");
            insert(h, player, new ItemStack(Items.COPPER_INGOT));
        });
        h.runAfterDelay(185, () -> {
            h.assertTrue(depot.getHeldItem().is(AllItems.COPPER_SHEET.get())
                    && press.getInputTank(0).getFluidAmount() == 800,
                    "Water press did not flatten a copper ingot on the Depot");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 220)
    public static void depotManualStackWithLatePower(GameTestHelper h) {
        var press = place(h);
        DepotBlockEntity depot = h.getBlockEntity(DEPOT);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        h.useBlock(PRESS, player);
        h.assertTrue(player.getMainHandItem().is(Items.BUCKET) && press.getInputTank(0).getFluidAmount() == 1000,
                "Right-clicking the press should supply one bucket of Water");
        insert(h, player, new ItemStack(Items.IRON_INGOT, 2));
        h.runAfterDelay(30, () -> {
            h.assertTrue(press.getMachineStatus() == MachineStatus.NO_POWER && depot.getHeldItem().getCount() == 2,
                    "Unpowered Depot press must hold the full stack");
            power(h);
        });
        h.runAfterDelay(190, () -> {
            h.assertTrue(press.getInputTank(0).getFluidAmount() == 800, "Expected two completed cycles");
            var pos = h.absolutePos(DEPOT);
            h.useBlock(DEPOT, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            h.assertTrue(player.getInventory().countItem(AllItems.IRON_SHEET.get()) == 2,
                    "Player did not receive both sheets");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 170)
    public static void depotOxygenLeavesTheRoastedIngot(GameTestHelper h) {
        var press = place(h);
        power(h);
        DepotBlockEntity depot = h.getBlockEntity(DEPOT);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModFluids.OXYGEN_BUCKET.get()));
        h.useBlock(PRESS, player);
        h.assertTrue(press.getInputTank(0).getFluidAmount() == 1000, "Oxygen bucket did not fill press");
        insert(h, player, new ItemStack(Items.RAW_IRON));
        h.runAfterDelay(145, () -> {
            h.assertTrue(depot.getHeldItem().is(Items.IRON_INGOT)
                    && press.getInputTank(0).getFluidAmount() == 850,
                    "Depot reprocessed the finished ingot. Found " + depot.getHeldItem() + " with "
                            + press.getInputTank(0).getFluidAmount() + " mB left");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 340)
    public static void depotFinishedOutputSurvivesReloadUntilReinserted(GameTestHelper h) {
        var press = place(h);
        power(h);
        DepotBlockEntity depot = h.getBlockEntity(DEPOT);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModFluids.OXYGEN_BUCKET.get()));
        h.useBlock(PRESS, player);
        insert(h, player, new ItemStack(Items.RAW_COPPER));
        int[] ingotCount = {0};
        h.runAfterDelay(85, () -> {
            h.assertTrue(depot.getHeldItem().is(Items.COPPER_INGOT),
                    "Could not roast raw copper before reload");
            ingotCount[0] = depot.getHeldItem().getCount();
            var registries = h.getLevel().registryAccess();
            h.setBlock(PRESS.east(), Blocks.AIR);
            var depotSave = depot.saveWithFullMetadata(registries);
            var pressSave = press.saveWithFullMetadata(registries);
            depot.setHeldItem(ItemStack.EMPTY); // Prevent block removal dropping a second copy into the reloaded Depot.
            h.setBlock(PRESS, Blocks.AIR);
            h.setBlock(DEPOT, Blocks.AIR);
            HydraulicPressBlockEntity loaded = place(h);
            DepotBlockEntity replaced = h.getBlockEntity(DEPOT);
            replaced.loadWithComponents(depotSave, registries);
            loaded.loadWithComponents(pressSave, registries);
            power(h);
        });
        h.runAfterDelay(160, () -> {
            HydraulicPressBlockEntity loaded = h.getBlockEntity(PRESS);
            DepotBlockEntity replaced = h.getBlockEntity(DEPOT);
            h.assertTrue(loaded.getSpeed() != 0 && replaced.getHeldItem().is(Items.COPPER_INGOT)
                    && loaded.getInputTank(0).getFluidAmount() == 850
                    && "tooltip.press.finished".equals(loaded.getBeltDiagnosticKey()),
                    "Expected a powered press with a finished ingot after reload. Got " + replaced.getHeldItem()
                            + " at " + loaded.getSpeed() + " RPM with " + loaded.getBeltDiagnosticKey());
            var pos = h.absolutePos(DEPOT);
            h.useBlock(DEPOT, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            h.assertTrue(player.getMainHandItem().is(Items.COPPER_INGOT)
                    && replaced.getHeldItem().isEmpty(), "Could not collect the finished ingot");
        });
        h.runAfterDelay(170, () -> insert(h, player, player.getMainHandItem()));
        h.runAfterDelay(300, () -> {
            HydraulicPressBlockEntity loaded = h.getBlockEntity(PRESS);
            DepotBlockEntity replaced = h.getBlockEntity(DEPOT);
            int expectedSheets = ingotCount[0] * 2;
            int expectedLeft = 850 - ingotCount[0] * 100;
            var pos = h.absolutePos(DEPOT);
            h.useBlock(DEPOT, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            int gotSheets = player.getInventory().countItem(AllItems.COPPER_SHEET.get());
            h.assertTrue(gotSheets == expectedSheets
                    && loaded.getInputTank(0).getFluidAmount() == expectedLeft,
                    "Expected " + expectedSheets + " sheets after intentional reinsert. Got " + gotSheets
                            + " (held=" + replaced.getHeldItem() + ") at " + loaded.getSpeed()
                            + " RPM with " + loaded.getInputTank(0).getFluidAmount()
                            + " mB and " + loaded.getBeltDiagnosticKey());
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void depotWrongFluidCanBeRecoveredByHand(GameTestHelper h) {
        var press = place(h);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        h.useBlock(PRESS, player);
        h.assertTrue(player.getMainHandItem().is(Items.BUCKET), "Expected an empty bucket after filling");
        h.useBlock(PRESS, player);
        h.assertTrue(player.getMainHandItem().is(Items.WATER_BUCKET) && press.getInputTank(0).isEmpty(),
                "Could not take a full bucket back out to correct a mix-up");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void depotIdleAndBlockedWarnings(GameTestHelper h) {
        var press = place(h);
        h.runAfterDelay(5, () -> {
            h.assertTrue(press.getMachineStatus() == MachineStatus.IDLE
                    && press.getWorkspaceWarningTranslationKey() == null,
                    "Empty Depot falsely reported as missing workspace");
            h.setBlock(DEPOT.above(), Blocks.STONE);
        });
        h.runAfterDelay(12, () -> {
            h.assertTrue("tooltip.press.blocked".equals(press.getWorkspaceWarningTranslationKey()),
                    "Missing blocked Depot clearance warning");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void depotDiagnosticReachesGoggles(GameTestHelper h) {
        var press = place(h);
        power(h);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        h.useBlock(PRESS, player);
        insert(h, player, new ItemStack(Items.RAW_GOLD));
        h.runAfterDelay(35, () -> {
            var registries = h.getLevel().registryAccess();
            var client = new HydraulicPressBlockEntity(press.getType(), press.getBlockPos(), press.getBlockState());
            client.readClient(press.writeClient(new CompoundTag(), registries), registries);
            h.assertTrue("tooltip.press.wrong_fluid".equals(client.getBeltDiagnosticKey()),
                    "Goggles never received the wrong fluid reason");
            h.assertTrue(client.getMachineStatus() == MachineStatus.IDLE,
                    "A wrong fluid is not a missing Depot");
            h.succeed();
        });
    }
}
