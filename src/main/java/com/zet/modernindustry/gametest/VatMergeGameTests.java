package com.zet.modernindustry.gametest;

import static com.zet.modernindustry.power.ReactionVatBlockEntity.steamStack;
import static com.zet.modernindustry.power.ReactionVatBlockEntity.syntheticStack;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE;

import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.ReactionVatBlock;
import com.zet.modernindustry.power.VatTransfers;
import com.zet.modernindustry.power.ReactionVatBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public class VatMergeGameTests {
    private static final BlockPos BRIDGE = new BlockPos(2, 2, 2);

    private static ReactionVatBlockEntity place(GameTestHelper h, BlockPos pos) {
        h.setBlock(pos, ModBlocks.REACTION_VAT.get().defaultBlockState());
        return h.getBlockEntity(pos);
    }

    private static void fill(GameTestHelper h, ReactionVatBlockEntity vat, FluidStack fluid) {
        h.assertTrue(vat.getFluidHandler().fill(fluid, EXECUTE) == fluid.getAmount(), "Could not fill vat");
    }

    @GameTest(template = "empty")
    public static void incompatibleOutputsStaySeparateOnJoinAndBreak(GameTestHelper h) {
        var east = place(h, BRIDGE.east());
        var west = place(h, BRIDGE.west());
        fill(h, east, new FluidStack(Fluids.WATER, 450));
        fill(h, west, syntheticStack(700));
        fill(h, east, steamStack(90));
        fill(h, west, steamStack(110));

        place(h, BRIDGE);
        h.assertTrue(!east.getControllerPos().equals(west.getControllerPos()), "Conflicting outputs joined");
        var state = h.getBlockState(BRIDGE);
        h.assertTrue((state.getValue(ReactionVatBlock.EAST) && h.getBlockState(BRIDGE.east()).getValue(ReactionVatBlock.WEST))
                || (state.getValue(ReactionVatBlock.WEST) && h.getBlockState(BRIDGE.west()).getValue(ReactionVatBlock.EAST)),
                "Missing boundary between pools");
        h.setBlock(BRIDGE, Blocks.AIR.defaultBlockState());
        h.assertTrue(east.getOutputFluid().getFluid() == Fluids.WATER && east.getOutputAmount() == 450
                && west.getSyntheticAmount() == 700, "Removing bridge overwrote a neighboring output");
        h.assertTrue(east.getInputAmount() == 90 && west.getInputAmount() == 110,
                "Compatible inputs pooled despite conflicting outputs");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void componentsSurviveBridge(GameTestHelper h) {
        var west = place(h, BRIDGE.west());
        var east = place(h, BRIDGE.east());
        var named = steamStack(500);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Test sample"));
        fill(h, west, named);
        fill(h, east, steamStack(500));
        place(h, BRIDGE);
        h.assertTrue(FluidStack.isSameFluidSameComponents(west.getInputFluid(), named)
                && FluidStack.isSameFluidSameComponents(east.getInputFluid(), steamStack(500))
                && west.getInputAmount() == 500 && east.getInputAmount() == 500,
                "Fluid components were combined");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "configToggle")
    public static void cappedPoolNeverLosesMembers(GameTestHelper h) {
        int limit = ModConfig.REACTION_VAT_MAX_POOL_BLOCKS.get();
        try {
            ModConfig.REACTION_VAT_MAX_POOL_BLOCKS.set(2);
            var west = place(h, BRIDGE.west());
            var center = place(h, BRIDGE);
            fill(h, west, steamStack(8000));
            var east = place(h, BRIDGE.east());
            h.assertTrue(west.getPoolSize() == 2 && center.getControllerBE() == west && east.getPoolSize() == 1
                    && west.getInputAmount() == 8000 && east.getInputAmount() == 0,
                    "A capped pool was partially reassigned");
            h.setBlock(BRIDGE.east(), Blocks.AIR.defaultBlockState());
            h.assertTrue(west.getInputAmount() == 8000 && center.getControllerBE() == west,
                    "Breaking an adjacent separate vat affected the full pool");
        } finally {
            ModConfig.REACTION_VAT_MAX_POOL_BLOCKS.set(limit);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void staleMembershipIsRepairedOnLoad(GameTestHelper h) {
        var controller = place(h, BRIDGE.west());
        place(h, BRIDGE);
        var member = place(h, BRIDGE.east());
        fill(h, controller, steamStack(1000));
        var registries = h.getLevel().registryAccess();
        var controllerSave = controller.saveWithFullMetadata(registries);
        var memberSave = member.saveWithFullMetadata(registries);
        h.setBlock(BRIDGE, Blocks.AIR.defaultBlockState());
        // Both chunks saved before the bridge was removed in the other chunk.
        controller.loadWithComponents(controllerSave, registries);
        member.loadWithComponents(memberSave, registries);
        h.runAfterDelay(3, () -> {
            h.assertTrue(controller.isController() && member.isController()
                    && controller.getPoolSize() == 1 && member.getPoolSize() == 1,
                    "Old save linked two disconnected vats");
            h.assertTrue(controller.getInputAmount() + member.getInputAmount() == 1000,
                    "Lost contents while repairing stale membership");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void unloadedSurvivorClaimsBothTanksOnce(GameTestHelper h) {
        var controller = place(h, BRIDGE.west());
        var member = place(h, BRIDGE);
        var registries = h.getLevel().registryAccess();
        var before = member.saveWithFullMetadata(registries);
        BlockPos old = controller.getBlockPos();
        BlockPos next = member.getBlockPos();
        // Recreate a member loading after its old controller was removed in another chunk.
        h.setBlock(BRIDGE.west(), Blocks.AIR.defaultBlockState());
        var transfers = VatTransfers.in(h.getLevel());
        transfers.defer(old, next, steamStack(5900), syntheticStack(125));
        var reloaded = VatTransfers.load(transfers.save(new CompoundTag(), registries), registries);
        h.assertTrue(reloaded.claim(BRIDGE, next) == null, "Unrelated controller claimed pending fluid");
        var saved = reloaded.claim(old, next);
        h.assertTrue(saved != null && saved.input().getAmount() == 5900 && saved.output().getAmount() == 125
                && reloaded.claim(old, next) == null, "Deferred contents must survive save and load exactly once");
        member.loadWithComponents(before, registries);
        h.runAfterDelay(3, () -> {
            h.assertTrue(member.isController() && member.getInputAmount() == 5900 && member.getSyntheticAmount() == 125
                    && transfers.claim(old, next) == null, "New controller failed to claim both pending tanks");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void fullSplitIsDrainOnlyAndSurvivesReload(GameTestHelper h) {
        var west = place(h, BRIDGE.west());
        var east = place(h, BRIDGE.east());
        var eastPort = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
                h.absolutePos(BRIDGE.east()), Direction.UP);
        h.assertTrue(eastPort != null, "Missing vat handler");
        fill(h, east, steamStack(4000));
        fill(h, west, steamStack(4000));
        place(h, BRIDGE);
        h.assertTrue(eastPort.getTankCapacity(0) == 12000 && eastPort.fill(steamStack(4000), EXECUTE) == 4000,
                "Cached port no longer points at merged pool");
        fill(h, west, syntheticStack(9001));
        h.setBlock(BRIDGE, Blocks.AIR.defaultBlockState());
        h.assertTrue(west.isController() && east.isController() && west.getPoolSize() == 1 && east.getPoolSize() == 1,
                "Split did not elect independent controllers");
        var registries = h.getLevel().registryAccess();
        var saved = east.saveWithFullMetadata(registries);
        eastPort.drain(steamStack(3000), EXECUTE);
        east.loadWithComponents(saved, registries);
        h.assertTrue(west.getInputAmount() == 6000 && east.getInputAmount() == 6000
                && west.getSyntheticAmount() + east.getSyntheticAmount() == 9001, "Split or reload lost contents");
        h.assertTrue(eastPort.fill(steamStack(10), SIMULATE) == 0 && eastPort.fill(steamStack(10), EXECUTE) == 0,
                "Split accepted more than nominal capacity");
        h.assertTrue(eastPort.drain(steamStack(2500), EXECUTE).getAmount() == 2500
                && eastPort.fill(steamStack(3000), EXECUTE) == 500 && east.getInputAmount() == 4000
                && west.getInputAmount() == 6000, "Split port did not honor its new capacity");
        h.succeed();
    }
}
