package com.zet.modernindustry.client.ponder;

import com.simibubi.create.content.decoration.palettes.AllPaletteBlocks;
import com.zet.modernindustry.datagen.PacerStories;
import com.zet.modernindustry.registry.PacerBlocks;
import com.zet.modernindustry.power.pacer.PressureReliefValveBlock;
import com.zet.modernindustry.power.pacer.PressureReliefValveBlockEntity;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Dedicated lesson explaining automatic dome pressure bleed, scrubber recovery, and unsealed rupture. */
public final class PressureReliefValvePonderScene {
    private PressureReliefValvePonderScene() {}

    public static void program(SceneBuilder builder, SceneBuildingUtil util) {
        var lesson = new PacerScene(PacerStories.RELIEF, builder, util, 7, .77f, -1.25f);
        var scene = lesson.scene;
        var select = util.select();
        var valve = util.grid().at(2, 2, 2);
        var scrubber = util.grid().at(1, 2, 2);
        var console = util.grid().at(1, 2, 3);
        var mega = select.fromTo(5, 2, 2, 5, 4, 2);

        lesson.reveal(select.fromTo(0, 1, 0, 4, 1, 4), Direction.UP);
        lesson.reveal(select.fromTo(0, 2, 0, 4, 5, 4)
                .substract(select.fromTo(1, 2, 1, 3, 4, 3)).substract(select.position(scrubber.west())), Direction.DOWN);
        lesson.reveal(valve);
        lesson.reveal(console);
        lesson.reveal(select.fromTo(scrubber.west(), scrubber), Direction.EAST);
        lesson.outline(valve, PonderPalette.WHITE, "rv", 95);
        lesson.caption(1, valve, PonderPalette.WHITE, 105);
        scene.idle(115);

        lesson.caption(2, valve, PonderPalette.OUTPUT, 110);
        scene.idle(25);
        scene.world().modifyBlockEntityNBT(select.position(valve), PressureReliefValveBlockEntity.class,
                tag -> tag.putInt("VentTicks", 20));
        scene.world().modifyBlock(valve, s -> s.setValue(PressureReliefValveBlock.VENTING, true), false);
        scene.effects().emitParticles(util.vector().topOf(valve),
                scene.effects().simpleParticleEmitter(ParticleTypes.WITCH, new Vec3(0, .09, 0)), .8f, 20);
        scene.idle(20);

        scene.world().modifyBlock(valve, s -> s.setValue(PressureReliefValveBlock.VENTING, false), false);
        scene.idle(75);
        scene.world().setKineticSpeed(select.fromTo(scrubber.west(), scrubber), 32);
        scene.effects().rotationSpeedIndicator(scrubber.west());
        lesson.outline(scrubber, PonderPalette.GREEN, "scrubber_clear", 95);
        lesson.caption(3, scrubber, PonderPalette.GREEN, 110);
        scene.idle(120);

        // Demonstrate unsealed / overpressured rupture breaking nearby dome glazing.
        var glass1 = util.grid().at(2, 3, 4);
        var glass2 = util.grid().at(3, 3, 4);
        scene.world().setBlock(valve, Blocks.AIR.defaultBlockState(), false);
        scene.world().setBlock(glass1, Blocks.AIR.defaultBlockState(), false);
        scene.world().setBlock(glass2, Blocks.AIR.defaultBlockState(), false);
        scene.effects().emitParticles(util.vector().centerOf(valve),
                scene.effects().simpleParticleEmitter(ParticleTypes.EXPLOSION, Vec3.ZERO), 1f, 8);
        lesson.outline(select.fromTo(glass1, glass2), PonderPalette.RED, "rupture", 105);
        lesson.caption(4, glass1, PonderPalette.RED, 115);
        scene.idle(125);
        scene.world().setBlock(valve, PacerBlocks.PRESSURE_RELIEF_VALVE.get()
                .defaultBlockState(), false);
        scene.world().setBlock(glass1, AllPaletteBlocks.FRAMED_GLASS.get().defaultBlockState(), false);
        scene.world().setBlock(glass2, AllPaletteBlocks.FRAMED_GLASS.get().defaultBlockState(), false);

        lesson.reveal(mega, Direction.WEST);
        lesson.outline(mega, PonderPalette.GREEN, "mega_safe", 105);
        lesson.caption(5, util.grid().at(5, 3, 2), PonderPalette.GREEN, 115);
        scene.idle(125);
        scene.markAsFinished();
    }
}
