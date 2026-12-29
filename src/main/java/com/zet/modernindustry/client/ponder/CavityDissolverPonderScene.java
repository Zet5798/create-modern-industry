package com.zet.modernindustry.client.ponder;

import com.zet.modernindustry.datagen.PacerStories;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.PacerBlocks;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Dedicated close-up lesson showing Cavity Dissolver setup, mining, obstruction stops, and swap. */
public final class CavityDissolverPonderScene {
    private CavityDissolverPonderScene() {}

    public static void program(SceneBuilder builder, SceneBuildingUtil util) {
        var lesson = new PacerScene(PacerStories.DISSOLVER, builder, util, 9, .38f, -5.8f);
        var scene = lesson.scene;
        var select = util.select();
        var center = util.grid().at(4, 4, 4);
        var ceiling = center.above(3);
        var rig = ceiling.above(8);

        var salt = select.fromTo(1, 1, 1, 7, 7, 7).substract(select.position(ceiling));
        lesson.reveal(salt, Direction.UP);
        lesson.reveal(select.fromTo(ceiling, rig.below()), Direction.DOWN);
        lesson.reveal(rig);
        lesson.caption(1, select.fromTo(ceiling, rig.below()), ceiling.above(), PonderPalette.WHITE, 105);
        scene.idle(115);

        lesson.hand(rig, 48);
        lesson.outline(salt, PonderPalette.INPUT, "cavern_size", 90);
        lesson.caption(2, rig, PonderPalette.INPUT, 100);
        scene.idle(110);

        var drive = select.fromTo(rig.west(2), rig);
        var water = select.fromTo(rig.above(), rig.above().east(2));
        var output = select.fromTo(rig.north().below(2), rig.north());
        lesson.reveal(select.fromTo(rig.west(2), rig.west()), Direction.EAST);
        lesson.reveal(water, Direction.DOWN);
        lesson.reveal(output, Direction.NORTH);
        scene.world().setKineticSpeed(drive, 32);
        scene.world().setKineticSpeed(select.position(rig.above().east()), -32);
        scene.effects().rotationSpeedIndicator(rig.west(2));
        lesson.item(rig.above().east(2), Items.WATER_BUCKET);
        lesson.outline(water, PonderPalette.BLUE, "water_in", 90);
        lesson.outline(output, PonderPalette.GREEN, "salt_out", 90);
        lesson.caption(3, rig, PonderPalette.BLUE, 115);
        scene.idle(58);
        lesson.item(rig.north().below(2), ModItems.SALT.get());
        scene.idle(67);

        scene.world().hideSection(select.fromTo(1, 1, 1, 7, 7, 3), Direction.NORTH);
        scene.idle(18);
        lesson.caption(4, center, PonderPalette.OUTPUT, 115);
        lesson.mineCutaway(center);
        scene.idle(88);

        // Demonstrate non-salt obstruction stopping the cut cleanly.
        var obstacle = center.east().above();
        scene.world().setBlock(obstacle, Blocks.DEEPSLATE.defaultBlockState(), false);
        scene.world().setKineticSpeed(drive, 0);
        lesson.outline(obstacle, PonderPalette.RED, "obstruction", 105);
        lesson.caption(5, obstacle, PonderPalette.RED, 115);
        scene.idle(125);
        scene.world().setBlock(obstacle, Blocks.AIR.defaultBlockState(), false);

        scene.world().hideSection(select.fromTo(rig.west(2), rig.west()), Direction.WEST);
        scene.world().hideSection(water, Direction.UP);
        scene.world().hideSection(output, Direction.NORTH);
        scene.idle(14);
        scene.world().setBlock(rig, PacerBlocks.WELLHEAD_FLANGE.get().defaultBlockState(), false);
        scene.effects().indicateSuccess(rig);
        lesson.caption(6, rig, PonderPalette.GREEN, 115);
        scene.idle(125);
        scene.markAsFinished();
    }
}
