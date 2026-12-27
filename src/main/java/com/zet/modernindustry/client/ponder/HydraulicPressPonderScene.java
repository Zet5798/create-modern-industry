package com.zet.modernindustry.client.ponder;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.zet.modernindustry.machine.IndustrialMachineBlock;
import com.zet.modernindustry.machine.hydraulicpress.HydraulicPressBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

public final class HydraulicPressPonderScene {

    private HydraulicPressPonderScene() {
    }

    public static void program(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("hydraulic_press", "Overhead High-Pressure Forging");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos depotPos = util.grid().at(2, 1, 2);
        BlockPos pressPos = util.grid().at(2, 3, 2);
        BlockPos motorPos = util.grid().at(3, 3, 2);

        scene.world().setBlock(depotPos, AllBlocks.DEPOT.get().defaultBlockState(), false);
        scene.world().setBlock(pressPos, ModBlocks.HYDRAULIC_PRESS.get().defaultBlockState()
                .setValue(IndustrialMachineBlock.FACING, Direction.NORTH)
                .setValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS, Direction.Axis.X), false);
        scene.world().setBlock(motorPos, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST), false);
        scene.world().setKineticSpeed(util.select().position(pressPos).add(util.select().position(motorPos)), 32);

        scene.world().showSection(util.select().position(depotPos), Direction.DOWN);
        scene.idle(8);
        scene.world().showSection(util.select().position(pressPos), Direction.DOWN);
        scene.world().showSection(util.select().position(motorPos), Direction.WEST);
        scene.idle(10);

        scene.overlay().showText(80)
                .attachKeyFrame()
                .text("Leave one clear block between the press and a Depot, Belt or Basin. Power the side shaft.")
                .pointAt(util.vector().centerOf(depotPos))
                .placeNearTarget();
        scene.idle(90);

        scene.world().modifyBlockEntity(pressPos, HydraulicPressBlockEntity.class, be -> {
            be.getFluidHandler().fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE);
        });
        scene.overlay().showControls(util.vector().topOf(pressPos), Pointing.DOWN, 35)
                .withItem(new ItemStack(Items.WATER_BUCKET));
        scene.world().createItemOnBeltLike(depotPos, Direction.UP, new ItemStack(Items.IRON_INGOT));
        scene.effects().rotationSpeedIndicator(motorPos);
        scene.effects().emitParticles(util.vector().topOf(depotPos),
                scene.effects().simpleParticleEmitter(ParticleTypes.CLOUD, new Vec3(0, 0.03, 0)), 2, 35);
        scene.overlay().showText(85)
                .attachKeyFrame()
                .colored(PonderPalette.INPUT)
                .text("Use 100 mB Water per Iron or Copper Ingot to forge a Sheet.")
                .pointAt(util.vector().centerOf(pressPos))
                .placeNearTarget();
        MachinePreview.animate(scene, pressPos, HydraulicPressBlockEntity.class, 0, 1, 40);
        scene.world().removeItemsFromBelt(depotPos);
        scene.world().createItemOnBeltLike(depotPos, Direction.UP, new ItemStack(AllItems.IRON_SHEET.get()));
        scene.idle(55);

        Fluid oxygen = ModFluids.OXYGEN.getSource();
        scene.world().modifyBlockEntity(pressPos, HydraulicPressBlockEntity.class, be -> {
            be.getInputTank(0).drain(1000, FluidAction.EXECUTE);
            be.getFluidHandler().fill(new FluidStack(oxygen, 1000), FluidAction.EXECUTE);
        });
        scene.overlay().showControls(util.vector().topOf(pressPos), Pointing.DOWN, 35)
                .withItem(new ItemStack(ModFluids.OXYGEN_BUCKET.get()));
        scene.world().removeItemsFromBelt(depotPos);
        scene.world().createItemOnBeltLike(depotPos, Direction.UP, new ItemStack(Items.RAW_IRON));
        scene.overlay().showText(85)
                .attachKeyFrame()
                .colored(PonderPalette.BLUE)
                .text("Use 100 mB Oxygen per ingot for two Sheets, or 150 mB Oxygen to roast raw ore for a bonus ingot chance.")
                .pointAt(util.vector().topOf(depotPos))
                .placeNearTarget();
        MachinePreview.animate(scene, pressPos, HydraulicPressBlockEntity.class, 0, 1, 40);
        scene.world().removeItemsFromBelt(depotPos);
        scene.world().createItemOnBeltLike(depotPos, Direction.UP, new ItemStack(Items.IRON_INGOT));
        scene.idle(50);

        // Swap Depot -> Basin for multi-sheet forging into Gear Blank.
        scene.world().setBlock(depotPos, AllBlocks.BASIN.get().defaultBlockState(), true);
        scene.world().modifyBlockEntity(depotPos, BasinBlockEntity.class, be -> {
            be.getInputInventory().insertItem(0, new ItemStack(AllItems.IRON_SHEET.get(), 2), false);
            be.getTanks().getFirst().getPrimaryHandler().fill(new FluidStack(Fluids.WATER, 500), FluidAction.EXECUTE);
        });
        scene.overlay().showControls(util.vector().topOf(depotPos), Pointing.DOWN, 40)
                .withItem(new ItemStack(ModItems.GEAR_BLANK.get()));
        scene.overlay().showText(85)
                .attachKeyFrame()
                .colored(PonderPalette.OUTPUT)
                .text("Over a Basin, two Iron or Copper Sheets + Water forge together into a Gear Blank")
                .pointAt(util.vector().centerOf(depotPos))
                .placeNearTarget();
        MachinePreview.animate(scene, pressPos, HydraulicPressBlockEntity.class, 0, 1, 40);
        scene.idle(55);

        scene.world().modifyBlockEntity(pressPos, HydraulicPressBlockEntity.class,
                HydraulicPressBlockEntity::clearPonderPreview);
        scene.world().setKineticSpeed(util.select().position(pressPos).add(util.select().position(motorPos)), 0);
        scene.markAsFinished();
    }
}
