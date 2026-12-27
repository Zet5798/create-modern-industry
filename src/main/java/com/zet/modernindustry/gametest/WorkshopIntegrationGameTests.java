package com.zet.modernindustry.gametest;

import java.util.List;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.content.redstone.smartObserver.SmartObserverBlock;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.FuelBurnerBlockEntity;
import com.zet.modernindustry.power.FuelCanisterItem;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public class WorkshopIntegrationGameTests {
    private static final BlockPos TARGET = new BlockPos(4, 3, 3);

    private static ItemStack canister(Fluid fluid, int amount) {
        ItemStack stack = new ItemStack(ModItems.FUEL_CANISTER.get());
        FuelCanisterItem.setStored(stack, new FluidStack(fluid, amount));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Supply"));
        return stack;
    }

    private static IFluidHandler tank(GameTestHelper h, BlockPos pos) {
        IFluidHandler tank = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(pos), Direction.WEST);
        h.assertTrue(tank != null, "Missing fluid port at " + pos);
        return tank;
    }

    private static IItemHandler items(GameTestHelper h, BlockPos pos) {
        IItemHandler handler = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(pos), Direction.WEST);
        h.assertTrue(handler != null, "Missing item port at " + pos);
        return handler;
    }

    /** Exercise Create's actual hand, ray trace and return inventory, including repeated USE. */
    private static void supply(GameTestHelper h, BlockPos pos, Block machine, ItemStack supply) {
        BlockPos arm = pos.west(2);
        h.setBlock(pos, machine);
        h.setBlock(arm, AllBlocks.DEPLOYER.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.EAST)
                .setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, false));
        h.runAfterDelay(4, () -> {
            h.assertTrue(items(h, arm).insertItem(0, supply.copy(), false).isEmpty(), "Deployer rejected " + supply);
            h.setBlock(arm.south(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                    .setValue(DirectionalKineticBlock.FACING, Direction.NORTH));
        });
    }

    private static ItemStack returned(GameTestHelper h, BlockPos pos) {
        BlockPos arm = pos.west(2);
        DeployerBlockEntity be = h.getBlockEntity(arm);
        h.assertTrue(be.getSpeed() != 0, "Deployer is not turning");
        IItemHandler inventory = items(h, arm);
        ItemStack result = ItemStack.EMPTY;
        for (int i = 0; i < inventory.getSlots(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            h.assertTrue(result.isEmpty() && stack.getCount() == 1, "Duplicate returns from " + pos);
            result = stack;
        }
        return result;
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 230)
    public static void deployersSupplyWorkshop(GameTestHelper h) {
        BlockPos press = TARGET, assembler = press.south(3), vat = assembler.south(3);
        BlockPos engine = vat.south(3), burner = engine.south(3);
        Fluid fuel = ModFluids.SYNTHETIC_FUEL.getSource();
        Fluid hydrogen = ModFluids.HYDROGEN.getSource();
        supply(h, press, ModBlocks.HYDRAULIC_PRESS.get(), new ItemStack(Items.WATER_BUCKET));
        supply(h, assembler, ModBlocks.PRECISION_ASSEMBLER.get(), new ItemStack(ModFluids.HYDROGEN_BUCKET.get()));
        supply(h, vat, ModBlocks.REACTION_VAT.get(), new ItemStack(ModFluids.SPENT_STEAM_BUCKET.get()));
        supply(h, engine, ModBlocks.FUEL_ENGINE.get(), canister(fuel, 4000));
        supply(h, burner, ModBlocks.FUEL_BURNER.get(), new ItemStack(fuel.getBucket()));

        // The engine burns one mB every four ticks by default. Check the first transfer
        // before the next rotation of the Deployer tops up any consumed fuel.
        boolean[] transferred = { false };
        h.onEachTick(() -> {
            if (transferred[0] || tank(h, engine).getFluidInTank(0).isEmpty()) return;
            ItemStack out = returned(h, engine);
            h.assertTrue(out.is(ModItems.FUEL_CANISTER.get()) && out.has(DataComponents.CUSTOM_NAME)
                    && FuelCanisterItem.getStored(out).getAmount() == 3000
                    && tank(h, engine).getFluidInTank(0).getAmount() == 1000, "Partial canister imbalance " + out);
            transferred[0] = true;
        });
        h.runAfterDelay(190, () -> {
            for (var pos : List.of(press, assembler, vat, burner)) {
                var out = returned(h, pos);
                h.assertTrue(out.is(Items.BUCKET), "Expected one empty bucket at " + pos + ", got " + out);
            }
            h.assertTrue(tank(h, press).getFluidInTank(0).getFluid() == Fluids.WATER
                    && tank(h, press).getFluidInTank(0).getAmount() == 1000, "Press lost its water");
            h.assertTrue(tank(h, assembler).getFluidInTank(0).getFluid() == hydrogen
                    && tank(h, assembler).getFluidInTank(0).getAmount() == 1000, "Assembler missing hydrogen");
            h.assertTrue(tank(h, vat).getFluidInTank(0).getFluid() == ModFluids.SPENT_STEAM.getSource(),
                    "Spent steam did not reach the Vat input");
            h.assertTrue(tank(h, burner).getFluidInTank(0).getFluid() == fuel, "Burner missing fuel");
            h.assertTrue(transferred[0], "Engine never received its canister");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 230)
    public static void deployersKeepBlockedSupplies(GameTestHelper h) {
        BlockPos burner = TARGET, press = burner.south(3), engine = press.south(3);
        Fluid fuel = ModFluids.SYNTHETIC_FUEL.getSource();
        supply(h, burner, ModBlocks.FUEL_BURNER.get(), new ItemStack(ModFluids.OXYGEN_BUCKET.get()));
        supply(h, press, ModBlocks.HYDRAULIC_PRESS.get(), canister(fuel, 4000));
        supply(h, engine, ModBlocks.FUEL_ENGINE.get(), new ItemStack(fuel.getBucket()));
        tank(h, engine).fill(new FluidStack(fuel, 500), FluidAction.EXECUTE);
        h.runAfterDelay(190, () -> {
            h.assertTrue(returned(h, burner).is(ModFluids.OXYGEN_BUCKET.get())
                    && tank(h, burner).getFluidInTank(1).isEmpty(), "An oxygen bucket cannot fit in 500 mB");
            h.assertTrue(FuelCanisterItem.getStored(returned(h, press)).getAmount() == 4000
                    && tank(h, press).getFluidInTank(0).isEmpty(), "Press accepted unrelated fuel");
            h.assertTrue(returned(h, engine).is(fuel.getBucket())
                    && tank(h, engine).getFluidInTank(0).getAmount() <= 500, "Half bucket consumed");
            for (var pos : List.of(burner, press, engine))
                h.assertTrue(h.getBlockState(pos.west()).isAir(), "Deployer spilled fluid at " + pos);
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 680)
    public static void fourItemDrainsReturnCanister(GameTestHelper h) {
        for (int i = 0; i < 4; i++)
            h.setBlock(TARGET.east(i), AllBlocks.ITEM_DRAIN.get());
        var output = TARGET.east(4);
        h.setBlock(output, AllBlocks.DEPOT.get());
        DepotBlockEntity depot = h.getBlockEntity(output);
        depot.setHeldItem(new ItemStack(Items.COBBLESTONE));
        var input = items(h, TARGET);
        Fluid fuel = ModFluids.SYNTHETIC_FUEL.getSource();
        ItemStack supply = canister(fuel, 4000);
        h.assertTrue(input.insertItem(0, supply.copy(), true).isEmpty() && input.getStackInSlot(0).isEmpty(),
                "Simulated insertion mutated the drain");
        h.assertTrue(input.insertItem(0, supply, false).isEmpty(), "Drain rejected fuel");
        h.runAfterDelay(300, () -> {
            h.assertTrue(depot.getHeldItem().is(Items.COBBLESTONE), "Occupied return Depot overwritten");
            for (int i = 0; i < 4; i++) {
                FluidStack stored = tank(h, TARGET.east(i)).getFluidInTank(0);
                h.assertTrue(stored.getFluid() == fuel && stored.getAmount() == 1000,
                        "Drain " + i + " held " + stored);
            }
            depot.setHeldItem(ItemStack.EMPTY);

            // The liquid and container leave by independent paths. Empty the first Drain
            // into a real Create tank while the cleared Depot receives the canister.
            BlockPos pump = TARGET.below();
            h.setBlock(pump.below(), AllBlocks.FLUID_TANK.get());
            h.setBlock(pump, AllBlocks.MECHANICAL_PUMP.get().defaultBlockState()
                    .setValue(DirectionalKineticBlock.FACING, Direction.DOWN));
            h.setBlock(pump.east(), AllBlocks.COGWHEEL.get().defaultBlockState()
                    .setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
            h.setBlock(pump.east().below(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                    .setValue(DirectionalKineticBlock.FACING, Direction.UP));
        });
        h.succeedWhen(() -> {
            ItemStack empty = depot.getHeldItem();
            h.assertTrue(empty.is(ModItems.FUEL_CANISTER.get()) && empty.getCount() == 1
                    && FuelCanisterItem.getStored(empty).isEmpty() && empty.has(DataComponents.CUSTOM_NAME),
                    "Waiting for a single named empty canister");
            FluidTankBlockEntity tank = h.getBlockEntity(TARGET.below(2));
            FluidStack stored = tank.getTankInventory().getFluid();
            h.assertTrue(stored.getFluid() == fuel && stored.getAmount() == 1000
                    && tank(h, TARGET).getFluidInTank(0).isEmpty(), "Waiting for the pump to transfer all fuel");
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 150)
    public static void stockSwitchAndObserverReadMachine(GameTestHelper h) {
        var meter = TARGET.west();
        var observer = TARGET.east();
        // An unfueled burner holds oxygen without consuming it.
        h.setBlock(TARGET, ModBlocks.FUEL_BURNER.get());
        h.setBlock(meter, AllBlocks.THRESHOLD_SWITCH.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        h.setBlock(observer, AllBlocks.SMART_OBSERVER.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        ThresholdSwitchBlockEntity sensor = h.getBlockEntity(meter);
        sensor.onWhenAbove = 350;
        sensor.offWhenBelow = 250;
        IFluidHandler tank = tank(h, TARGET);
        tank.fill(new FluidStack((Fluid) ModFluids.OXYGEN.getSource(), 400), FluidAction.EXECUTE);
        h.runAfterDelay(55, () -> {
            h.assertTrue(sensor.getStockLevel() == 400 && sensor.getMaxLevel() == 1500 && sensor.isPowered(),
                    "Burner level switch " + sensor.getStockLevel() + "/" + sensor.getMaxLevel());
            h.assertTrue(h.getBlockState(observer).getValue(SmartObserverBlock.POWERED), "Oxygen was not detected");
            tank.drain(400, FluidAction.EXECUTE);
        });
        h.runAfterDelay(125, () -> {
            h.assertTrue(sensor.getStockLevel() == 0 && !sensor.isPowered()
                    && !h.getBlockState(observer).getValue(SmartObserverBlock.POWERED), "Stale sensors");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void burnerWrenchPreservesContents(GameTestHelper h) {
        for (Block block : List.<Block>of(ModBlocks.HYDRAULIC_PRESS.get(), ModBlocks.ELECTROLYZER.get(),
                ModBlocks.ELECTROREFINING_CELL.get(), ModBlocks.CENTRIFUGE.get(), ModBlocks.PRECISION_ASSEMBLER.get(),
                ModBlocks.FUEL_BURNER.get(), ModBlocks.FUEL_ENGINE.get(), ModBlocks.INDUSTRIAL_TURBINE.get(),
                ModBlocks.REACTION_VAT.get()))
            h.assertTrue(block instanceof IWrenchable, "Missing Create wrench support for " + block);

        var pos = new BlockPos(2, 2, 2);
        h.setBlock(pos, ModBlocks.FUEL_BURNER.get());
        FuelBurnerBlockEntity burner = h.getBlockEntity(pos);
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        var wrench = AllItems.WRENCH.asStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        var absolute = h.absolutePos(pos);
        var context = new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false));
        var oxygen = new FluidStack((Fluid) ModFluids.OXYGEN.getSource(), 500);
        burner.getFluidHandler().fill(oxygen, FluidAction.EXECUTE);
        wrench.useOn(context);
        h.assertTrue(h.getBlockState(pos).is(ModBlocks.FUEL_BURNER.get())
                && burner.getOxygenAmount() == 500, "Wrench discarded oxygen");
        burner.getFluidHandler().drain(oxygen, FluidAction.EXECUTE);
        wrench.useOn(context);
        h.assertTrue(h.getBlockState(pos).isAir(), "Empty burner resisted pickup");
        h.succeed();
    }
}
