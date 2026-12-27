package com.zet.modernindustry.client.ponder;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.zet.modernindustry.machine.IndustrialMachineBlock;
import com.zet.modernindustry.machine.precisionassembler.AssemblerMotion;
import com.zet.modernindustry.machine.precisionassembler.PrecisionAssemblerBlockEntity;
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
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

public final class PrecisionAssemblerPonderScene {

    private PrecisionAssemblerPonderScene() {
    }

    public static void program(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("precision_assembler", "Overhead Gantry Assembly");
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(1.52f);
        scene.showBasePlate();
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos basinPos = util.grid().at(2, 1, 2);
        BlockPos gantryPos = util.grid().at(2, 3, 2);
        BlockPos motorPos = util.grid().at(3, 3, 2);

        scene.world().setBlock(basinPos, AllBlocks.BASIN.get().defaultBlockState(), false);
        scene.world().setBlock(gantryPos, ModBlocks.PRECISION_ASSEMBLER.get().defaultBlockState()
                .setValue(IndustrialMachineBlock.FACING, Direction.NORTH)
                .setValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS, Direction.Axis.X), false);
        scene.world().setBlock(motorPos, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST), false);
        scene.world().setKineticSpeed(util.select().position(gantryPos).add(util.select().position(motorPos)), 0);

        scene.world().showSection(util.select().position(basinPos), Direction.DOWN);
        scene.idle(8);
        scene.world().showSection(util.select().position(gantryPos), Direction.DOWN);
        scene.world().showSection(util.select().position(motorPos), Direction.WEST);
        scene.idle(10);

        scene.overlay().showText(80)
                .attachKeyFrame()
                .text("Leave one clear block between the Precision Assembler and the Basin. Drive a side shaft.")
                .pointAt(util.vector().centerOf(gantryPos.below()))
                .placeNearTarget();
        scene.idle(90);

        var plate = new ItemStack(AllItems.IRON_SHEET.get());
        var gear = new ItemStack(ModItems.GEAR_BLANK.get());
        var tube = new ItemStack(AllItems.ELECTRON_TUBE.get());
        var output = new ItemStack(ModItems.INDUSTRIAL_COMPONENT.get());
        var inputs = new ItemStack[] { plate, gear, tube };
        scene.overlay().showText(90)
                .attachKeyFrame()
                .colored(PonderPalette.INPUT)
                .text("Add an Iron or Copper Sheet, a Gear Blank and an Electron Tube to the Basin.")
                .pointAt(util.vector().centerOf(basinPos))
                .placeNearTarget();
        for (int i = 0; i < inputs.length; i++) {
            int slot = i;
            scene.overlay().showControls(util.vector().topOf(basinPos), Pointing.DOWN, 24)
                    .withItem(inputs[i]);
            scene.world().modifyBlockEntity(basinPos, BasinBlockEntity.class,
                    be -> be.getInputInventory().setStackInSlot(slot, inputs[slot].copy()));
            scene.idle(31);
        }

        Fluid hydrogen = ModFluids.HYDROGEN.getSource();
        scene.world().modifyBlockEntity(gantryPos, PrecisionAssemblerBlockEntity.class,
                be -> be.getFluidHandler().fill(new FluidStack(hydrogen, 1000), FluidAction.EXECUTE));
        scene.overlay().showControls(util.vector().topOf(gantryPos), Pointing.RIGHT, 38)
                .withItem(new ItemStack(ModFluids.HYDROGEN_BUCKET.get()));
        scene.overlay().showText(85)
                .attachKeyFrame()
                .colored(PonderPalette.BLUE)
                .text("Supply Hydrogen to the assembler or the Basin. Each Industrial Component takes 250 mB.")
                .pointAt(util.vector().centerOf(gantryPos).add(0, .38, -.46))
                .placeNearTarget();
        scene.idle(90);

        var drive = util.select().position(gantryPos).add(util.select().position(motorPos));
        scene.world().setKineticSpeed(drive, 16);
        scene.world().modifyBlockEntity(gantryPos, PrecisionAssemblerBlockEntity.class,
                be -> be.previewAssembly(plate, gear, tube, output));
        scene.effects().rotationSpeedIndicator(motorPos);
        scene.overlay().showText(125)
                .attachKeyFrame()
                .text("The gripper seats each part on the copper table. If rotation stops, the gripper holds its position.")
                .pointAt(util.vector().centerOf(gantryPos).add(0, -.05, -.4))
                .placeNearTarget();
        // Slow the three pickups for inspection, pausing once with the gear held.
        for (int i = 0; i < inputs.length; i++) {
            int slot = i;
            float from = AssemblerMotion.PLACE_END * i / inputs.length;
            float to = AssemblerMotion.PLACE_END * (i + 1) / inputs.length;
            float grip = from + (to - from) * .27f;
            float lifted = from + (to - from) * .48f;
            MachinePreview.animate(scene, gantryPos, PrecisionAssemblerBlockEntity.class, from, grip, 12);
            scene.world().modifyBlockEntity(basinPos, BasinBlockEntity.class,
                    be -> be.getInputInventory().setStackInSlot(slot, ItemStack.EMPTY));
            MachinePreview.animate(scene, gantryPos, PrecisionAssemblerBlockEntity.class, grip, lifted, 10);
            if (i == 1) {
                scene.world().setKineticSpeed(drive, 0);
                scene.idle(24);
                scene.world().setKineticSpeed(drive, 16);
            }
            MachinePreview.animate(scene, gantryPos, PrecisionAssemblerBlockEntity.class, lifted, to, 23);
        }

        MachinePreview.animate(scene, gantryPos, PrecisionAssemblerBlockEntity.class,
                AssemblerMotion.PLACE_END, AssemblerMotion.JOIN, 14);
        scene.effects().emitParticles(util.vector().topOf(basinPos).add(0, .45, .05),
                scene.effects().simpleParticleEmitter(ParticleTypes.CRIT, new Vec3(0, .05, 0)), 2, 5);
        scene.world().modifyBlockEntity(gantryPos, PrecisionAssemblerBlockEntity.class,
                be -> be.getInputTank(0).drain(250, FluidAction.EXECUTE));
        MachinePreview.animate(scene, gantryPos, PrecisionAssemblerBlockEntity.class,
                AssemblerMotion.JOIN, .88f, 15);
        scene.overlay().showText(90)
                .attachKeyFrame()
                .colored(PonderPalette.OUTPUT)
                .text("Collect the finished Industrial Component from the Basin. Use it in Sequenced Assembly to make an Industry Core.")
                .pointAt(util.vector().topOf(basinPos))
                .placeNearTarget();
        scene.idle(18);
        MachinePreview.animate(scene, gantryPos, PrecisionAssemblerBlockEntity.class, .88f, 1, 21);
        scene.world().modifyBlockEntity(basinPos, BasinBlockEntity.class,
                be -> be.getOutputInventory().setStackInSlot(0, output.copy()));
        scene.world().modifyBlockEntity(gantryPos, PrecisionAssemblerBlockEntity.class,
                PrecisionAssemblerBlockEntity::clearPonderPreview);
        scene.world().setKineticSpeed(drive, 0);
        scene.overlay().showControls(util.vector().topOf(basinPos), Pointing.DOWN, 40).withItem(output);
        scene.idle(60);
        scene.markAsFinished();
    }
}
