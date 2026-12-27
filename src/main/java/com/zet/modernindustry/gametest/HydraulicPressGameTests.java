package com.zet.modernindustry.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltPart;
import com.simibubi.create.content.kinetics.belt.BeltSlope;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.machine.IndustrialMachineBlock;
import com.zet.modernindustry.machine.IndustrialMachineBlockEntity;
import com.zet.modernindustry.machine.hydraulicpress.HydraulicPressBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
public class HydraulicPressGameTests {

    private static final BlockPos WORK_POS = new BlockPos(2, 2, 2);
    private static final BlockPos PRESS_POS = new BlockPos(2, 4, 2);
    private static final BlockPos MOTOR_POS = new BlockPos(3, 4, 2);

    private static BlockState pressState() {
        return ModBlocks.HYDRAULIC_PRESS.get().defaultBlockState()
                .setValue(IndustrialMachineBlock.FACING, Direction.NORTH)
                .setValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS, Direction.Axis.X);
    }

    private static void placeOverheadPress(GameTestHelper helper, boolean withMotor) {
        helper.setBlock(PRESS_POS, pressState());
        if (withMotor) {
            helper.setBlock(MOTOR_POS, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                    .setValue(DirectionalKineticBlock.FACING, Direction.WEST));
        }
    }

    @GameTest(template = "empty", timeoutTicks = 240)
    public void depotWaterForgesIronSheet(GameTestHelper helper) {
        helper.setBlock(WORK_POS, AllBlocks.DEPOT.get().defaultBlockState());
        placeOverheadPress(helper, true);

        HydraulicPressBlockEntity press = helper.getBlockEntity(PRESS_POS);
        DepotBlockEntity depot = helper.getBlockEntity(WORK_POS);
        helper.assertTrue(press != null && depot != null, "Press or Depot missing");
        helper.assertTrue(press.getFluidHandler().fill(new FluidStack(Fluids.WATER, 500), FluidAction.EXECUTE) == 500,
                "Could not fill press buffer");
        depot.setHeldItem(new ItemStack(Items.IRON_INGOT));

        helper.succeedWhen(() -> {
            ItemStack held = depot.getHeldItem();
            helper.assertTrue(held.is(AllItems.IRON_SHEET.get()),
                    "Expected Depot item to transform into Iron Sheet, got " + held);
            helper.assertTrue(press.getFluidHandler().getFluidInTank(0).getAmount() == 400,
                    "Expected 100 mB water consumed from press buffer");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 240)
    public void depotOxygenRoastsRawIron(GameTestHelper helper) {
        helper.setBlock(WORK_POS, AllBlocks.DEPOT.get().defaultBlockState());
        placeOverheadPress(helper, true);

        HydraulicPressBlockEntity press = helper.getBlockEntity(PRESS_POS);
        DepotBlockEntity depot = helper.getBlockEntity(WORK_POS);
        helper.assertTrue(press != null && depot != null, "Press or Depot missing");
        Fluid oxygen = ModFluids.OXYGEN.getSource();
        helper.assertTrue(press.getFluidHandler().fill(new FluidStack(oxygen, 500), FluidAction.EXECUTE) == 500,
                "Could not fill oxygen buffer");
        depot.setHeldItem(new ItemStack(Items.RAW_IRON));

        helper.succeedWhen(() -> {
            ItemStack held = depot.getHeldItem();
            helper.assertTrue(held.is(Items.IRON_INGOT) && held.getCount() >= 1 && held.getCount() <= 2,
                    "Expected Oxygen roasting to produce 1-2 Iron Ingots, got " + held);
            helper.assertTrue(press.getFluidHandler().getFluidInTank(0).getAmount() == 350,
                    "Expected 150 mB oxygen consumed");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 260)
    public void basinForgesGearBlank(GameTestHelper helper) {
        helper.setBlock(WORK_POS, AllBlocks.BASIN.get().defaultBlockState());
        placeOverheadPress(helper, true);

        BasinBlockEntity basin = helper.getBlockEntity(WORK_POS);
        helper.assertTrue(basin != null, "Basin missing");
        basin.getInputInventory().insertItem(0, new ItemStack(AllItems.IRON_SHEET.get(), 2), false);
        basin.getTanks().getFirst().getPrimaryHandler().fill(new FluidStack(Fluids.WATER, 250), FluidAction.EXECUTE);

        helper.succeedWhen(() -> {
            ItemStack out = basin.getOutputInventory().getStackInSlot(0);
            helper.assertTrue(out.is(ModItems.GEAR_BLANK.get()) && out.getCount() == 1,
                    "Expected Gear Blank in Basin output, got " + out);
            helper.assertTrue(basin.getTanks().getFirst().getPrimaryHandler().isEmpty(),
                    "Basin water must be consumed");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 120)
    public void idleWithoutRotation(GameTestHelper helper) {
        helper.setBlock(WORK_POS, AllBlocks.BASIN.get().defaultBlockState());
        placeOverheadPress(helper, false);

        BasinBlockEntity basin = helper.getBlockEntity(WORK_POS);
        HydraulicPressBlockEntity press = helper.getBlockEntity(PRESS_POS);
        helper.assertTrue(basin != null && press != null, "Basin or Press missing");
        basin.getInputInventory().insertItem(0, new ItemStack(AllItems.IRON_SHEET.get(), 2), false);
        basin.getTanks().getFirst().getPrimaryHandler().fill(new FluidStack(Fluids.WATER, 250), FluidAction.EXECUTE);

        helper.runAfterDelay(50, () -> {
            helper.assertTrue(basin.getOutputInventory().getStackInSlot(0).isEmpty(),
                    "Output must remain empty at 0 RPM");
            helper.assertTrue(press.getMachineStatus() == IndustrialMachineBlockEntity.MachineStatus.NO_POWER,
                    "Expected NO_POWER status, got " + press.getMachineStatus());
            helper.assertTrue(!press.isActivelyProcessing(), "Must not animate/sound at 0 RPM");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public void noWorkspaceWarning(GameTestHelper helper) {
        placeOverheadPress(helper, false);
        HydraulicPressBlockEntity press = helper.getBlockEntity(PRESS_POS);
        helper.assertTrue(press != null, "Press missing");
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(press.getMachineStatus() == IndustrialMachineBlockEntity.MachineStatus.NO_WORKSPACE,
                    "Expected NO_WORKSPACE, got " + press.getMachineStatus());
            helper.assertValueEqual(press.getWorkspaceWarningTranslationKey(), "tooltip.actor.no_press_workspace",
                    "Missing press workspace warning key");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 120, batch = "configPause")
    public void zeroSpeedMultiplierPausesStatus(GameTestHelper helper) {
        helper.setBlock(WORK_POS, AllBlocks.BASIN.get().defaultBlockState());
        placeOverheadPress(helper, true);
        BasinBlockEntity basin = helper.getBlockEntity(WORK_POS);
        HydraulicPressBlockEntity press = helper.getBlockEntity(PRESS_POS);
        basin.getInputInventory().insertItem(0, new ItemStack(AllItems.IRON_SHEET.get(), 2), false);
        basin.getTanks().getFirst().getPrimaryHandler().fill(new FluidStack(Fluids.WATER, 250), FluidAction.EXECUTE);
        ModConfig.HYDRAULIC_PRESS_SPEED_MULTIPLIER.set(0.0);

        helper.runAfterDelay(20, () -> {
            boolean paused = !press.isActivelyProcessing()
                    && press.getMachineStatus() == IndustrialMachineBlockEntity.MachineStatus.SPEED_DISABLED;
            ModConfig.HYDRAULIC_PRESS_SPEED_MULTIPLIER.set(1.0);
            helper.assertTrue(paused, "Expected SPEED_DISABLED when speed multiplier is 0");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 280)
    public void movingBeltWaterForgesIronSheet(GameTestHelper helper) {
        BlockPos startPos = new BlockPos(2, 2, 1);
        BlockPos midPos = new BlockPos(2, 2, 2);
        BlockPos endPos = new BlockPos(2, 2, 3);
        BlockPos beltMotorPos = new BlockPos(3, 2, 1);

        BlockState baseBelt = AllBlocks.BELT.get().defaultBlockState()
                .setValue(BeltBlock.HORIZONTAL_FACING, Direction.SOUTH)
                .setValue(BeltBlock.SLOPE, BeltSlope.HORIZONTAL)
                .setValue(BeltBlock.CASING, false);
        helper.setBlock(startPos, baseBelt.setValue(BeltBlock.PART, BeltPart.START));
        helper.setBlock(midPos, baseBelt.setValue(BeltBlock.PART, BeltPart.MIDDLE));
        helper.setBlock(endPos, baseBelt.setValue(BeltBlock.PART, BeltPart.END));
        BeltBlock.initBelt(helper.getLevel(), helper.absolutePos(startPos));
        helper.setBlock(beltMotorPos, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST));

        placeOverheadPress(helper, true);
        HydraulicPressBlockEntity press = helper.getBlockEntity(PRESS_POS);
        helper.assertTrue(press != null, "Press missing");
        press.getFluidHandler().fill(new FluidStack(Fluids.WATER, 500), FluidAction.EXECUTE);

        helper.runAfterDelay(2, () -> {
            BeltBlockEntity mid = helper.getBlockEntity(midPos);
            helper.assertTrue(mid != null, "BeltBlockEntity missing");
            BeltBlockEntity controller = mid.getControllerBE();
            helper.assertTrue(controller != null && Math.abs(controller.getSpeed()) > 0.01f,
                    "Expected moving belt powered by Creative Motor");
            TransportedItemStack tis = new TransportedItemStack(new ItemStack(Items.IRON_INGOT));
            tis.beltPosition = controller.getBeltMovementSpeed() >= 0 ? 0.5f : 2.5f;
            controller.getInventory().addItem(tis);

            helper.succeedWhen(() -> {
                boolean foundSheet = controller.getInventory().getTransportedItems().stream()
                        .anyMatch(item -> item.stack.is(AllItems.IRON_SHEET.get()));
                helper.assertTrue(foundSheet, "Expected moving belt item to be forged into Iron Sheet");
                helper.assertTrue(press.getFluidHandler().getFluidInTank(0).getAmount() == 400,
                        "Expected 100 mB water consumed from press buffer");
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 240)
    public void adjacentTankSuppliesPressFluid(GameTestHelper helper) {
        helper.setBlock(WORK_POS, AllBlocks.DEPOT.get().defaultBlockState());
        placeOverheadPress(helper, true);
        BlockPos tankPos = PRESS_POS.north();
        helper.setBlock(tankPos, AllBlocks.FLUID_TANK.get().defaultBlockState());

        DepotBlockEntity depot = helper.getBlockEntity(WORK_POS);
        IFluidHandler tankCap = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
                helper.absolutePos(tankPos), Direction.SOUTH);
        helper.assertTrue(depot != null && tankCap != null, "Depot or adjacent Fluid Tank cap missing");
        Fluid oxygen = ModFluids.OXYGEN.getSource();
        helper.assertTrue(tankCap.fill(new FluidStack(oxygen, 500), FluidAction.EXECUTE) == 500,
                "Could not fill adjacent tank with Oxygen");
        depot.setHeldItem(new ItemStack(Items.IRON_INGOT));

        helper.succeedWhen(() -> {
            helper.assertTrue(depot.getHeldItem().is(AllItems.IRON_SHEET.get())
                            && depot.getHeldItem().getCount() == 2,
                    "Expected Press to pull Oxygen from adjacent tank and forge 2 Iron Sheets");
            helper.assertTrue(tankCap.getFluidInTank(0).getAmount() == 400,
                    "Expected 100 mB Oxygen consumed from adjacent tank");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public void diagnosticKeysAndMidPressRecovery(GameTestHelper helper) {
        helper.setBlock(WORK_POS, AllBlocks.DEPOT.get().defaultBlockState());
        placeOverheadPress(helper, true);
        HydraulicPressBlockEntity press = helper.getBlockEntity(PRESS_POS);
        DepotBlockEntity depot = helper.getBlockEntity(WORK_POS);
        helper.assertTrue(press != null && depot != null, "Press or Depot missing");

        // Dry press + iron ingot -> tooltip.press.no_fluid (Depot travels 16 ticks to center)
        depot.setHeldItem(new ItemStack(Items.IRON_INGOT));
        helper.runAfterDelay(25, () -> {
            helper.assertValueEqual(press.getBeltDiagnosticKey(), "tooltip.press.no_fluid",
                    "Expected no_fluid diagnostic when dry");

            // Fill water (wrong fluid for Raw Gold) -> tooltip.press.wrong_fluid
            press.getFluidHandler().fill(new FluidStack(Fluids.WATER, 500), FluidAction.EXECUTE);
            depot.setHeldItem(new ItemStack(Items.RAW_GOLD));
            helper.runAfterDelay(25, () -> {
                helper.assertValueEqual(press.getBeltDiagnosticKey(), "tooltip.press.wrong_fluid",
                        "Expected wrong_fluid diagnostic for Raw Gold with water");

                // Unpressable item -> tooltip.press.no_recipe
                depot.setHeldItem(new ItemStack(Items.COBBLESTONE));
                helper.runAfterDelay(25, () -> {
                    helper.assertValueEqual(press.getBeltDiagnosticKey(), "tooltip.press.no_recipe",
                            "Expected no_recipe diagnostic for cobblestone");

                    // Start pressing Iron Ingot, yank it mid-press, swap to Basin, confirm clean recovery
                    depot.setHeldItem(new ItemStack(Items.IRON_INGOT));
                    helper.runAfterDelay(25, () -> {
                        depot.setHeldItem(ItemStack.EMPTY);
                        helper.runAfterDelay(10, () -> {
                            helper.setBlock(WORK_POS, AllBlocks.BASIN.get().defaultBlockState());
                            BasinBlockEntity basin = helper.getBlockEntity(WORK_POS);
                            basin.getInputInventory().insertItem(0,
                                    new ItemStack(AllItems.IRON_SHEET.get(), 2), false);
                            basin.getTanks().getFirst().getPrimaryHandler()
                                    .fill(new FluidStack(Fluids.WATER, 250), FluidAction.EXECUTE);
                            helper.succeedWhen(() -> helper.assertTrue(
                                    basin.getOutputInventory().getStackInSlot(0).is(ModItems.GEAR_BLANK.get()),
                                    "Expected Basin processing to resume cleanly after interrupted Depot press"));
                        });
                    });
                });
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 160)
    public void stateSurvivesSaveLoad(GameTestHelper helper) {
        helper.setBlock(WORK_POS, AllBlocks.BASIN.get().defaultBlockState());
        placeOverheadPress(helper, true);
        BasinBlockEntity basin = helper.getBlockEntity(WORK_POS);
        HydraulicPressBlockEntity press = helper.getBlockEntity(PRESS_POS);
        basin.getInputInventory().insertItem(0, new ItemStack(AllItems.IRON_SHEET.get(), 2), false);
        basin.getTanks().getFirst().getPrimaryHandler().fill(new FluidStack(Fluids.WATER, 250), FluidAction.EXECUTE);
        press.getFluidHandler().fill(new FluidStack(Fluids.WATER, 500), FluidAction.EXECUTE);

        helper.runAfterDelay(15, () -> {
            float savedProgress = press.getWorkProgress();
            helper.assertTrue(savedProgress > 0.0f && savedProgress < 1.0f,
                    "Expected partial progress before save/load, got " + savedProgress);
            CompoundTag saved = press.saveWithFullMetadata(helper.getLevel().registryAccess());
            helper.setBlock(MOTOR_POS, Blocks.AIR);
            helper.setBlock(PRESS_POS, Blocks.AIR);
            helper.setBlock(PRESS_POS, pressState());

            HydraulicPressBlockEntity loaded = helper.getBlockEntity(PRESS_POS);
            loaded.loadWithComponents(saved, helper.getLevel().registryAccess());
            helper.assertTrue(Math.abs(loaded.getWorkProgress() - savedProgress) < 0.001f,
                    "Progress did not survive save/load");
            helper.assertTrue(loaded.getFluidHandler().getFluidInTank(0).getAmount() == 500,
                    "Buffer fluid did not survive save/load");
            helper.succeed();
        });
    }
}
