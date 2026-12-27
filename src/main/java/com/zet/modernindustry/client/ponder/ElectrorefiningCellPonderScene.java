package com.zet.modernindustry.client.ponder;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.zet.modernindustry.machine.IndustrialMachineBlock;
import com.zet.modernindustry.machine.electrorefining.ElectrorefiningCellBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;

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

public final class ElectrorefiningCellPonderScene {

    private ElectrorefiningCellPonderScene() {
    }

    public static void program(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("electrorefining_cell", "Dipping Ore with the Electrorefining Hoist");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos basinPos = util.grid().at(2, 1, 2);
        BlockPos hoistPos = util.grid().at(2, 3, 2);
        BlockPos motorPos = util.grid().at(3, 3, 2);

        scene.world().setBlock(basinPos, AllBlocks.BASIN.get().defaultBlockState(), false);
        scene.world().modifyBlockEntity(basinPos, BasinBlockEntity.class,
                be -> be.getTanks().getFirst().getPrimaryHandler().fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE));
        scene.world().setBlock(hoistPos, ModBlocks.ELECTROREFINING_CELL.get().defaultBlockState()
                .setValue(IndustrialMachineBlock.FACING, Direction.NORTH)
                .setValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS, Direction.Axis.X), false);
        scene.world().setBlock(motorPos, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST), false);
        scene.world().setKineticSpeed(util.select().position(hoistPos).add(util.select().position(motorPos)), 32);

        scene.world().showSection(util.select().position(basinPos), Direction.DOWN);
        scene.idle(8);
        scene.world().showSection(util.select().position(hoistPos), Direction.DOWN);
        scene.world().showSection(util.select().position(motorPos), Direction.WEST);
        scene.idle(10);

        scene.overlay().showText(85)
                .attachKeyFrame()
                .text("Mount the Electrorefining Cell 2 blocks above a Create Basin holding Water or Caustic Solution")
                .pointAt(util.vector().centerOf(hoistPos))
                .placeNearTarget();
        scene.idle(90);

        // Animate dipping crushed raw copper down on the chain!
        ItemStack crushed = new ItemStack(AllItems.CRUSHED_COPPER.get());
        ItemStack refined = new ItemStack(Items.COPPER_INGOT);
        scene.world().modifyBlockEntity(hoistPos, ElectrorefiningCellBlockEntity.class, be -> {
            be.setPonderDisplayItems(crushed, refined);
            be.setPonderPreview(true, 0);
        });
        scene.effects().rotationSpeedIndicator(motorPos);
        scene.effects().emitParticles(util.vector().topOf(basinPos),
                scene.effects().simpleParticleEmitter(ParticleTypes.ELECTRIC_SPARK, new Vec3(0, 0.05, 0)), 2, 40);
        scene.overlay().showText(85)
                .attachKeyFrame()
                .text("Crushed raw ore rides the unspooling chain right down into the liquid bath")
                .pointAt(util.vector().centerOf(basinPos).add(0, 0.6, 0))
                .placeNearTarget();
        MachinePreview.animate(scene, hoistPos, ElectrorefiningCellBlockEntity.class, 0, 0.45f, 35);
        scene.idle(60);

        Fluid caustic = ModFluids.CAUSTIC_SOLUTION.getSource();
        scene.world().modifyBlockEntity(basinPos, BasinBlockEntity.class, be -> {
            be.getTanks().getFirst().getPrimaryHandler().drain(1000, FluidAction.EXECUTE);
            be.getTanks().getFirst().getPrimaryHandler().fill(new FluidStack(caustic, 1000), FluidAction.EXECUTE);
        });
        scene.overlay().showText(85)
                .attachKeyFrame()
                .colored(PonderPalette.OUTPUT)
                .text("Water refines 1:1 into pure ingots; Caustic Solution adds a bonus ingot chance and copper sulfate")
                .pointAt(util.vector().centerOf(basinPos))
                .placeNearTarget();
        scene.idle(90);

        scene.overlay().showText(85)
                .attachKeyFrame()
                .colored(PonderPalette.BLUE)
                .text("Pure ingots hoist back out and leave Copper Sulfate Solution in the Basin to pipe away")
                .pointAt(util.vector().centerOf(basinPos).add(0, 0.8, 0))
                .placeNearTarget();
        MachinePreview.animate(scene, hoistPos, ElectrorefiningCellBlockEntity.class, 0.70f, 1, 40);
        scene.idle(55);

        scene.world().modifyBlockEntity(hoistPos, ElectrorefiningCellBlockEntity.class,
                ElectrorefiningCellBlockEntity::clearPonderPreview);
        scene.world().setKineticSpeed(util.select().position(hoistPos).add(util.select().position(motorPos)), 0);
        scene.markAsFinished();
    }
}
