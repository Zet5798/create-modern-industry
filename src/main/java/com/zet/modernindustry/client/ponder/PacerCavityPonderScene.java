package com.zet.modernindustry.client.ponder;

import com.zet.modernindustry.datagen.PacerStories;
import com.zet.modernindustry.power.pacer.PacerNozzleBlock;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.PacerBlocks;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

public final class PacerCavityPonderScene {
    private PacerCavityPonderScene() {}

    public static void program(SceneBuilder builder, SceneBuildingUtil util) {
        var lesson = new PacerScene(PacerStories.CAVITY, builder, util, 9, .41f, -5.6f);
        var scene = lesson.scene;
        var select = util.select();
        var center = util.grid().at(4, 4, 4);
        var ceiling = center.above(3);
        var rig = ceiling.above(8);
        var salt = select.fromTo(1, 1, 1, 7, 7, 7).substract(select.position(ceiling));
        lesson.reveal(salt, Direction.UP);
        lesson.item(center.above(3).west(), ModItems.SALT_DOME_PROBE.get());
        lesson.caption(1, center.above(2).north(3), PonderPalette.INPUT, 105);
        scene.idle(115);
        lesson.reveal(select.fromTo(ceiling, rig.below()), Direction.DOWN);
        lesson.wrench(ceiling.above(2), 46);
        lesson.outline(select.fromTo(ceiling, rig.below()), PonderPalette.WHITE, "shaft", 95);
        lesson.caption(2, ceiling.above(3), PonderPalette.WHITE, 100);
        scene.idle(110);
        var drive = select.fromTo(rig, rig.east(2));
        lesson.reveal(drive, Direction.DOWN);
        lesson.item(rig, Items.WATER_BUCKET);
        scene.world().setKineticSpeed(drive, 32);
        scene.effects().rotationSpeedIndicator(rig.east(2));
        lesson.caption(3, rig, PonderPalette.BLUE, 108);
        scene.idle(118);

        scene.world().hideSection(select.fromTo(1, 1, 1, 7, 7, 3), Direction.NORTH);
        scene.idle(20);
        lesson.caption(4, center, PonderPalette.OUTPUT, 112);
        lesson.mineCutaway(center);
        lesson.item(rig, ModItems.SALT.get());
        scene.idle(87);
        var sump = center.below(3);
        scene.world().setBlock(sump, PacerBlocks.SUMP_DRAIN.get().defaultBlockState(), false);
        lesson.outline(sump, PonderPalette.GREEN, "sump", 105);
        lesson.caption(5, sump, PonderPalette.GREEN, 95);
        scene.idle(105);
        var nozzle = center.above(2).east(2);
        scene.world().setBlock(nozzle, PacerBlocks.SPRAY_NOZZLE.get().defaultBlockState()
                .setValue(PacerNozzleBlock.FACING, Direction.WEST), false);
        lesson.line(ceiling.below(), nozzle, PonderPalette.INPUT, 100);
        lesson.outline(nozzle, PonderPalette.INPUT, "nozzle_r", 105);
        lesson.caption(6, nozzle, PonderPalette.INPUT, 112);
        scene.idle(122);
        // A lined box has flat walls and an empty 5³ interior. Replace the
        // whole visible half, including the rounded cut's old nozzle position.
        var box = select.fromTo(1, 1, 4, 7, 7, 7);
        var interior = select.fromTo(2, 2, 4, 6, 6, 6);
        var shell = box.substract(interior).substract(select.position(ceiling)).substract(select.position(sump));
        scene.world().setBlocks(interior, Blocks.AIR.defaultBlockState(), false);
        scene.world().setBlocks(shell, PacerBlocks.CAVITY_LINER.get().defaultBlockState(), false);
        scene.world().setBlocks(select.fromTo(3, 3, 7, 5, 4, 7),
                PacerBlocks.ARMORED_VIEWPORT.get().defaultBlockState(), false);
        for (Direction side : new Direction[] {Direction.EAST, Direction.WEST}) {
            var port = center.above(2).relative(side, 3);
            scene.world().setBlock(port, PacerBlocks.SPRAY_NOZZLE.get().defaultBlockState()
                    .setValue(PacerNozzleBlock.FACING, side.getOpposite()), false);
            lesson.outline(port, PonderPalette.INPUT, side, 105);
        }
        lesson.caption(7, shell, center.above(2).west(3), PonderPalette.WHITE, 118);
        scene.idle(128);
        scene.world().setKineticSpeed(drive, 0);
        scene.world().hideSection(select.fromTo(rig.east(), rig.east(2)), Direction.EAST);
        scene.world().setBlock(rig, PacerBlocks.WELLHEAD_FLANGE.get().defaultBlockState(), false);
        scene.effects().indicateSuccess(rig);
        lesson.caption(8, rig, PonderPalette.GREEN, 110);
        scene.idle(120);
        scene.markAsFinished();
    }
}
