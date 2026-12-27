package com.zet.modernindustry.client.ponder;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.zet.modernindustry.machine.IndustrialMachineBlock;
import com.zet.modernindustry.machine.centrifuge.CentrifugeBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

public final class CentrifugePonderScene {

    private CentrifugePonderScene() {
    }

    public static void program(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("centrifuge", "Spinning Fluids in a Basin");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos basinPos = util.grid().at(2, 1, 2);
        BlockPos spinnerPos = util.grid().at(2, 3, 2);
        BlockPos motorPos = util.grid().at(3, 3, 2);

        Fluid sulfate = ModFluids.COPPER_SULFATE_SOLUTION.getSource();
        scene.world().setBlock(basinPos, AllBlocks.BASIN.get().defaultBlockState(), false);
        scene.world().modifyBlockEntity(basinPos, BasinBlockEntity.class,
                be -> be.getTanks().getFirst().getPrimaryHandler().fill(new FluidStack(sulfate, 1000), FluidAction.EXECUTE));
        scene.world().setBlock(spinnerPos, ModBlocks.CENTRIFUGE.get().defaultBlockState()
                .setValue(IndustrialMachineBlock.FACING, Direction.NORTH)
                .setValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS, Direction.Axis.X), false);
        scene.world().setBlock(motorPos, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST), false);
        scene.world().setKineticSpeed(util.select().position(spinnerPos).add(util.select().position(motorPos)), 48);

        scene.world().showSection(util.select().position(basinPos), Direction.DOWN);
        scene.idle(8);
        scene.world().showSection(util.select().position(spinnerPos), Direction.DOWN);
        scene.world().showSection(util.select().position(motorPos), Direction.WEST);
        scene.idle(10);

        scene.overlay().showText(85)
                .attachKeyFrame()
                .text("Mount the Centrifuge 2 blocks above a Create Basin; its rotor basket drops straight inside")
                .pointAt(util.vector().centerOf(spinnerPos))
                .placeNearTarget();
        scene.idle(90);

        scene.world().modifyBlockEntity(spinnerPos, CentrifugeBlockEntity.class,
                be -> be.setPonderPreview(true, 0.5f));
        scene.effects().rotationSpeedIndicator(motorPos);
        scene.effects().emitParticles(util.vector().topOf(basinPos),
                scene.effects().simpleParticleEmitter(ParticleTypes.SPLASH, new Vec3(0, 0.05, 0)), 2, 40);
        scene.overlay().showText(85)
                .attachKeyFrame()
                .colored(PonderPalette.BLUE)
                .text("Spinning Copper Sulfate Solution separates Copper Nuggets and clean Water inside the Basin")
                .pointAt(util.vector().centerOf(basinPos))
                .placeNearTarget();
        scene.idle(90);

        Fluid caustic = ModFluids.CAUSTIC_SOLUTION.getSource();
        scene.world().modifyBlockEntity(basinPos, BasinBlockEntity.class, be -> {
            be.getTanks().getFirst().getPrimaryHandler().drain(1000, FluidAction.EXECUTE);
            be.getTanks().getFirst().getPrimaryHandler().fill(new FluidStack(caustic, 1000), FluidAction.EXECUTE);
        });
        scene.overlay().showText(85)
                .attachKeyFrame()
                .colored(PonderPalette.OUTPUT)
                .text("Caustic Solution recovers Salt crystals and Water so brine lines can recycle salt")
                .pointAt(util.vector().centerOf(basinPos))
                .placeNearTarget();
        scene.idle(90);

        scene.overlay().showText(85)
                .attachKeyFrame()
                .colored(PonderPalette.OUTPUT)
                .text("Use Funnels, Belts and Pipes on the Basin to automate every output")
                .pointAt(util.vector().centerOf(basinPos))
                .placeNearTarget();
        scene.idle(90);

        scene.world().modifyBlockEntity(spinnerPos, CentrifugeBlockEntity.class,
                CentrifugeBlockEntity::clearPonderPreview);
        scene.world().setKineticSpeed(util.select().position(spinnerPos).add(util.select().position(motorPos)), 0);
        scene.markAsFinished();
    }
}
