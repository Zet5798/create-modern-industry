package com.zet.modernindustry.gametest;

import java.util.List;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.machine.IndustrialMachineBlock;
import com.zet.modernindustry.machine.MachineFluidInputs;
import com.zet.modernindustry.machine.hydraulicpress.HydraulicPressBlockEntity;
import com.zet.modernindustry.power.ReactionVatBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public class PressFluidGameTests {

    private static final BlockPos WORKSPACE = new BlockPos(2, 2, 2);
    private static final BlockPos PRESS = WORKSPACE.above(2);

    private static void placePressPair(GameTestHelper helper) {
        var state = ModBlocks.HYDRAULIC_PRESS.get().defaultBlockState()
                .setValue(IndustrialMachineBlock.FACING, Direction.NORTH)
                .setValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS, Direction.Axis.X);
        helper.setBlock(PRESS, state);
        helper.setBlock(PRESS.north(), state);
        helper.setBlock(PRESS.east(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST));

        HydraulicPressBlockEntity locked = helper.getBlockEntity(PRESS.north());
        helper.assertTrue(locked.getFluidHandler().fill(new FluidStack(Fluids.WATER, 500), FluidAction.EXECUTE) == 500,
                "Could not fill neighbouring press");
    }

    @GameTest(template = "empty", timeoutTicks = 230)
    public static void splitSupplySkipsLockedTank(GameTestHelper helper) {
        helper.setBlock(WORKSPACE, AllBlocks.BASIN.get().defaultBlockState());
        placePressPair(helper);
        HydraulicPressBlockEntity press = helper.getBlockEntity(PRESS);
        HydraulicPressBlockEntity locked = helper.getBlockEntity(PRESS.north());
        BasinBlockEntity basin = helper.getBlockEntity(WORKSPACE);
        press.getFluidHandler().fill(new FluidStack(Fluids.WATER, 100), FluidAction.EXECUTE);
        basin.getInputInventory().insertItem(0, new ItemStack(AllItems.IRON_SHEET.get(), 2), false);

        helper.runAfterDelay(95, () -> {
            helper.assertTrue(press.getInputTank(0).getFluidAmount() == 100
                    && basin.getInputInventory().getStackInSlot(0).getCount() == 2,
                    "An inaccessible tank must not cause partial consumption");
            var water = basin.getTanks().getFirst().getPrimaryHandler();
            water.fill(new FluidStack(Fluids.WATER, 200), FluidAction.EXECUTE);
            helper.succeedWhen(() -> {
                helper.assertTrue(basin.getOutputInventory().getStackInSlot(0).is(ModItems.GEAR_BLANK.get()),
                        "Press failed to resume after topping up the Basin");
                helper.assertTrue(locked.getInputTank(0).getFluidAmount() == 500 && press.getInputTank(0).isEmpty()
                        && water.getFluidAmount() == 50, "Expected exactly 100 mB local plus 150 mB from the Basin");
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 230)
    public static void depotUsesExactFluidStack(GameTestHelper helper) {
        helper.setBlock(WORKSPACE, AllBlocks.DEPOT.get().defaultBlockState());
        placePressPair(helper);
        HydraulicPressBlockEntity press = helper.getBlockEntity(PRESS);
        DepotBlockEntity depot = helper.getBlockEntity(WORKSPACE);
        FluidStack named = new FluidStack(Fluids.WATER, 50);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Named water"));
        press.getFluidHandler().fill(named, FluidAction.EXECUTE);
        depot.setHeldItem(new ItemStack(Items.IRON_INGOT));
        helper.runAfterDelay(95, () -> {
            helper.assertTrue(depot.getHeldItem().is(Items.IRON_INGOT)
                    && FluidStack.matches(press.getInputTank(0).getFluid(), named),
                    "Depot work must leave partial inputs alone");
            press.getFluidHandler().fill(named.copyWithAmount(75), FluidAction.EXECUTE);
            helper.succeedWhen(() -> {
                helper.assertTrue(depot.getHeldItem().is(AllItems.IRON_SHEET.get()),
                        "Depot failed to press using named water");
                helper.assertTrue(FluidStack.matches(press.getInputTank(0).getFluid(), named.copyWithAmount(25)),
                        "Expected 25 mB of named water left in the cylinder");
            });
        });
    }

    @GameTest(template = "empty")
    public static void repeatedIngredientsAndAliasedHandlers(GameTestHelper helper) {
        MachineFluidInputs inputs = new MachineFluidInputs(() -> {});
        FluidTank tank = new FluidTank(500);
        FluidStack named = new FluidStack(Fluids.WATER, 200);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Named water"));
        tank.setFluid(named);
        var requirements = List.of(SizedFluidIngredient.of(Fluids.WATER, 150), SizedFluidIngredient.of(Fluids.WATER, 100));
        helper.assertTrue(!inputs.canSupply(List.of(tank, tank), requirements) && tank.getFluidAmount() == 200,
                "Same handler was counted twice");
        tank.fill(named.copyWithAmount(100), FluidAction.EXECUTE);
        helper.assertTrue(inputs.consume(List.of(tank), requirements, () -> true)
                && FluidStack.matches(tank.getFluid(), named.copyWithAmount(50)),
                "Repeated drains must reserve the exact named fluid once");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void twoVatPortsShareOneReservation(GameTestHelper helper) {
        BlockPos corner = new BlockPos(2, 1, 2);
        for (BlockPos pos : List.of(corner, corner.east(), corner.south()))
            helper.setBlock(pos, ModBlocks.REACTION_VAT.get().defaultBlockState());
        ReactionVatBlockEntity a = helper.getBlockEntity(corner.east());
        ReactionVatBlockEntity b = helper.getBlockEntity(corner.south());
        a.getFluidHandler().fill(new FluidStack(Fluids.WATER, 150), FluidAction.EXECUTE);
        var ports = List.of(a.getFluidHandler(), b.getFluidHandler());
        var water = List.of(SizedFluidIngredient.of(Fluids.WATER, 250));
        var inputs = new MachineFluidInputs(() -> {});
        helper.assertTrue(!inputs.canSupply(ports, water), "Two ports counted the same vat water twice");
        b.getFluidHandler().fill(new FluidStack(Fluids.WATER, 100), FluidAction.EXECUTE);
        helper.assertTrue(inputs.consume(ports, water, () -> true) && a.getOutputAmount() == 0,
                "The full water charge should be consumed exactly once");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void failedDrainRetainsFluidAcrossReload(GameTestHelper helper) {
        FluidTank normal = new FluidTank(100);
        normal.setFluid(new FluidStack(Fluids.WATER, 100));
        FluidTank changing = new FluidTank(100) {
            @Override
            public FluidStack drain(FluidStack request, FluidAction action) {
                return super.drain(action == FluidAction.EXECUTE ? request.copyWithAmount(40) : request, action);
            }

            @Override
            public int fill(FluidStack resource, FluidAction action) {
                return 0; // Output-only handler cannot accept refunds.
            }
        };
        changing.setFluid(new FluidStack(Fluids.WATER, 100));
        MachineFluidInputs inputs = new MachineFluidInputs(() -> {});
        var requirements = List.of(SizedFluidIngredient.of(Fluids.WATER, 200));
        helper.assertTrue(!inputs.consume(List.of(normal, changing), requirements, () -> {
            throw new AssertionError("Items consumed after a short drain");
        }), "Drain unexpectedly succeeded");
        helper.assertTrue(normal.getFluidAmount() == 100 && changing.getFluidAmount() == 60, "Missing rollback");

        CompoundTag tag = new CompoundTag();
        inputs.write(tag, helper.getLevel().registryAccess());
        MachineFluidInputs reloaded = new MachineFluidInputs(() -> {});
        reloaded.read(tag, helper.getLevel().registryAccess());
        FluidTank fresh = new FluidTank(200);
        fresh.setFluid(new FluidStack(Fluids.WATER, 160));
        helper.assertTrue(!reloaded.consume(List.of(fresh), requirements, () -> false) && fresh.getFluidAmount() == 160,
                "Cancelled item commit did not refund fluids");
        helper.assertTrue(reloaded.consume(List.of(fresh), requirements, () -> true) && fresh.isEmpty(),
                "Could not reuse 40 mB after reload");
        helper.assertTrue(!reloaded.canSupply(List.of(), List.of(SizedFluidIngredient.of(Fluids.WATER, 1))),
                "Spent recovery fluid still available");
        helper.succeed();
    }
}
