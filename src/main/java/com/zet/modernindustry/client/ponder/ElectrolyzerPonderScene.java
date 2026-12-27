package com.zet.modernindustry.client.ponder;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.zet.modernindustry.machine.IndustrialMachineBlock;
import com.zet.modernindustry.machine.electrolyzer.ElectrolyzerBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModItems;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

public final class ElectrolyzerPonderScene {

    private ElectrolyzerPonderScene() {
    }

    public static void program(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("electrolyzer", "Electrolysis with the Electrolyzer");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos basinPos = util.grid().at(2, 1, 2);
        BlockPos headPos = util.grid().at(2, 3, 2);
        BlockPos motorPos = util.grid().at(3, 3, 2);
        BlockPos gasPipePos = util.grid().at(2, 4, 2);

        scene.world().setBlock(basinPos, AllBlocks.BASIN.get().defaultBlockState(), false);
        scene.world().modifyBlockEntity(basinPos, BasinBlockEntity.class,
                be -> be.getTanks().getFirst().getPrimaryHandler().fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE));
        scene.world().setBlock(headPos, ModBlocks.ELECTROLYZER.get().defaultBlockState()
                .setValue(IndustrialMachineBlock.FACING, Direction.NORTH)
                .setValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS, Direction.Axis.X), false);
        scene.world().setBlock(motorPos, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST), false);
        scene.world().setBlock(gasPipePos, AllBlocks.FLUID_PIPE.get().defaultBlockState()
                .setValue(BlockStateProperties.DOWN, true).setValue(BlockStateProperties.UP, true), false);
        scene.world().setKineticSpeed(util.select().position(headPos).add(util.select().position(motorPos)), 0);

        scene.world().showSection(util.select().position(basinPos), Direction.DOWN);
        scene.idle(8);
        scene.world().showSection(util.select().position(headPos), Direction.DOWN);
        scene.idle(8);
        scene.overlay().showText(85)
                .attachKeyFrame()
                .colored(PonderPalette.BLUE)
                .text("Place the Electrolyzer 2 blocks above a Create Basin filled with water")
                .pointAt(util.vector().centerOf(basinPos))
                .placeNearTarget();
        scene.idle(90);

        scene.world().showSection(util.select().position(motorPos), Direction.WEST);
        scene.world().showSection(util.select().position(gasPipePos), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(85)
                .attachKeyFrame()
                .text("Twin electrodes reach right down into the Basin; pipe gases out the top brass nipples")
                .pointAt(util.vector().centerOf(gasPipePos))
                .placeNearTarget();
        scene.idle(90);

        scene.world().setKineticSpeed(util.select().position(headPos).add(util.select().position(motorPos)), 32);
        scene.world().modifyBlockEntity(headPos, ElectrolyzerBlockEntity.class,
                be -> be.setPonderPreview(true, 0.5f));
        scene.effects().rotationSpeedIndicator(motorPos);
        scene.effects().emitParticles(util.vector().topOf(basinPos),
                scene.effects().simpleParticleEmitter(ParticleTypes.BUBBLE, new Vec3(0, 0.08, 0)), 2, 40);
        scene.overlay().showText(85)
                .attachKeyFrame()
                .colored(PonderPalette.OUTPUT)
                .text("Plain water splits into Hydrogen and Oxygen gas rising out the top manifold")
                .pointAt(util.vector().centerOf(headPos))
                .placeNearTarget();
        scene.idle(90);

        ItemStack salt = new ItemStack(ModItems.SALT.get());
        scene.world().modifyBlockEntity(basinPos, BasinBlockEntity.class,
                be -> be.getInputInventory().insertItem(0, salt, false));
        scene.overlay().showControls(util.vector().topOf(basinPos), Pointing.DOWN, 40).withItem(salt);
        scene.overlay().showText(90)
                .attachKeyFrame()
                .colored(PonderPalette.OUTPUT)
                .text("Drop Salt into the Basin to run brine electrolysis, pooling dense Caustic Solution below")
                .pointAt(util.vector().centerOf(basinPos))
                .placeNearTarget();
        scene.idle(95);

        scene.world().modifyBlockEntity(headPos, ElectrolyzerBlockEntity.class,
                ElectrolyzerBlockEntity::clearPonderPreview);
        scene.world().setKineticSpeed(util.select().position(headPos).add(util.select().position(motorPos)), 0);
        scene.markAsFinished();
    }
}
