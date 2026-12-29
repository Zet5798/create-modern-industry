package com.zet.modernindustry.client.ponder;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.decoration.palettes.AllPaletteBlocks;
import com.zet.modernindustry.datagen.PacerStories;
import com.zet.modernindustry.power.pacer.PacerPortBlockEntity;
import com.zet.modernindustry.power.pacer.PressureReliefValveBlock;
import com.zet.modernindustry.power.pacer.PressureReliefValveBlockEntity;
import com.zet.modernindustry.registry.ModItems;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class PacerDomePonderScene {
    private PacerDomePonderScene() {}

    public static void program(SceneBuilder builder, SceneBuildingUtil util) {
        var lesson = new PacerScene(PacerStories.DOME, builder, util, 11, .51f, -2.35f);
        var scene = lesson.scene;
        var select = util.select();
        var head = util.grid().at(5, 3, 5);
        var scrubber = head.north(2);
        var breech = head.above();
        var relief = head.west(2).below();
        var exchanger = head.south().east(3);

        lesson.reveal(select.fromTo(0, 1, 0, 10, 1, 10), Direction.UP);
        lesson.reveal(select.fromTo(head.below(), head), Direction.DOWN);
        lesson.caption(1, head, PonderPalette.WHITE, 98);
        scene.idle(108);
        lesson.reveal(head.north());
        lesson.reveal(head.south());
        lesson.caption(2, head.north(), PonderPalette.INPUT, 110);
        scene.idle(120);
        var shaft = select.fromTo(util.grid().at(0, 3, 3), scrubber);
        lesson.reveal(shaft, Direction.DOWN);
        scene.world().setKineticSpeed(shaft, 32);
        scene.effects().rotationSpeedIndicator(scrubber.west());
        lesson.caption(3, scrubber, PonderPalette.OUTPUT, 105);
        scene.idle(115);
        lesson.reveal(breech);
        lesson.reveal(breech.above());
        lesson.item(breech.above(), ModItems.STANDARD_PULSE_CHARGE.get());
        lesson.caption(4, breech, PonderPalette.GREEN, 100);
        scene.idle(110);
        lesson.reveal(select.fromTo(head.south().below(), exchanger.west().below()), Direction.UP);
        lesson.reveal(select.fromTo(exchanger.west(), exchanger.east(2)), Direction.DOWN);
        scene.world().setKineticSpeed(select.position(head.south().below().east()), 32);
        lesson.caption(5, exchanger, PonderPalette.OUTPUT, 110);
        scene.idle(120);

        lesson.reveal(relief);
        lesson.caption(6, relief, PonderPalette.RED, 110);
        scene.idle(18);
        scene.world().modifyBlockEntityNBT(select.position(relief), PressureReliefValveBlockEntity.class,
                tag -> tag.putInt("VentTicks", 20));
        scene.world().modifyBlock(relief, state -> state.setValue(PressureReliefValveBlock.VENTING, true), false);
        scene.effects().emitParticles(util.vector().topOf(relief),
                scene.effects().simpleParticleEmitter(ParticleTypes.WITCH, new Vec3(0, .08, 0)), .6f, 20);
        scene.idle(20);
        scene.world().modifyBlock(relief, state -> state.setValue(PressureReliefValveBlock.VENTING, false), false);
        scene.idle(82);

        // Reveal the shell with the front wall (z=0) cut away so controls remain unobstructed,
        // and highlight sealed pass-through penetrations (pipe, shaft, closed Iron Door).
        var fullShell = select.fromTo(0, 2, 0, 10, 9, 10)
                .substract(select.fromTo(1, 2, 1, 9, 5, 9))
                .substract(select.position(util.grid().at(0, 3, 3)))
                .substract(select.position(util.grid().at(10, 3, 6)));
        var shellCutaway = fullShell.substract(select.fromTo(0, 2, 0, 10, 9, 0));
        lesson.reveal(shellCutaway, Direction.DOWN);
        lesson.outline(util.grid().at(10, 3, 6), PonderPalette.GREEN, "pipe_pass", 105);
        lesson.outline(util.grid().at(0, 3, 3), PonderPalette.GREEN, "shaft_pass", 105);
        lesson.outline(select.fromTo(10, 2, 4, 10, 3, 4), PonderPalette.GREEN, "door_pass", 105);
        lesson.caption(7, util.grid().at(3, 9, 10), PonderPalette.WHITE, 102);
        scene.idle(112);
        var hole = util.grid().at(5, 4, 10);
        scene.world().setBlock(hole, Blocks.AIR.defaultBlockState(), false);
        scene.effects().emitParticles(util.vector().centerOf(hole),
                scene.effects().simpleParticleEmitter(DustParticleOptions.REDSTONE, Vec3.ZERO), .75f, 72);
        lesson.outline(hole, PonderPalette.RED, "leak", 95);
        lesson.caption(8, hole, PonderPalette.RED, 114);
        scene.idle(80);
        scene.world().setBlock(hole, AllPaletteBlocks.FRAMED_GLASS.get().defaultBlockState(), false);
        scene.effects().indicateSuccess(hole);
        scene.idle(44);
        scene.world().hideSection(shellCutaway, Direction.UP);
        scene.idle(20);
        lesson.reveal(head.west());
        lesson.item(head.below(), AllItems.WRENCH.get());
        lesson.caption(9, head.west(), PonderPalette.BLUE, 110);
        scene.idle(120);
        lesson.caption(10, breech, PonderPalette.GREEN, 125);
        lesson.item(breech.above(), ModItems.STANDARD_PULSE_CHARGE.get());
        scene.idle(45);
        scene.world().modifyBlockEntity(head.south(), PacerPortBlockEntity.class, be -> be.previewValve(true));
        for (int tick = 0; tick <= 28; tick++) {
            float t = tick / 28f;
            scene.world().modifyBlockEntity(breech, PacerPortBlockEntity.class, be -> be.previewDrop(t, 3, false));
            scene.idle(1);
        }
        scene.world().modifyBlockEntity(breech, PacerPortBlockEntity.class, be -> be.previewDrop(-1, 0, false));
        scene.idle(26);
        scene.world().modifyBlockEntity(head.south(), PacerPortBlockEntity.class, be -> be.previewValve(false));
        scene.idle(35);
        scene.markAsFinished();
    }
}
