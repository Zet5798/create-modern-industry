package com.zet.modernindustry.client.ponder;

import com.zet.modernindustry.datagen.PacerStories;
import com.zet.modernindustry.power.pacer.PacerPortBlockEntity;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.PacerBlocks;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Dedicated lesson covering standalone destructive Drop Breech drops vs linked safe firing. */
public final class DropBreechPonderScene {
    private DropBreechPonderScene() {}

    public static void program(SceneBuilder builder, SceneBuildingUtil util) {
        var lesson = new PacerScene(PacerStories.BREECH, builder, util, 5, .82f, -1.7f);
        var scene = lesson.scene;
        var select = util.select();
        var breech = util.grid().at(2, 5, 2);
        var chute = breech.above();
        var button = breech.west();
        var impact = util.grid().at(2, 1, 2);

        lesson.reveal(select.fromTo(0, 1, 0, 4, 1, 4), Direction.UP);
        lesson.reveal(breech);
        lesson.reveal(chute);
        lesson.item(chute, ModItems.STANDARD_PULSE_CHARGE.get());
        lesson.caption(1, breech, PonderPalette.INPUT, 105);
        scene.idle(115);

        lesson.reveal(select.position(button), Direction.EAST);
        lesson.outline(button, PonderPalette.RED, "pulse_danger", 95);
        lesson.caption(2, button, PonderPalette.RED, 110);
        scene.idle(15);
        scene.world().toggleRedstonePower(select.position(button));
        scene.effects().indicateRedstone(button);
        for (int tick = 0; tick <= 22; tick++) {
            float t = tick / 22f;
            scene.world().modifyBlockEntity(breech, PacerPortBlockEntity.class, be -> be.previewDrop(t, 4, false));
            scene.idle(1);
        }
        scene.world().modifyBlockEntity(breech, PacerPortBlockEntity.class, be -> be.previewDrop(-1, 0, false));
        scene.world().toggleRedstonePower(select.position(button));
        scene.effects().emitParticles(util.vector().centerOf(impact.above()),
                scene.effects().simpleParticleEmitter(ParticleTypes.EXPLOSION_EMITTER, Vec3.ZERO), 1f, 8);
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                if (Math.abs(dx) + Math.abs(dz) <= 1)
                    scene.world().setBlock(impact.offset(dx, 0, dz), Blocks.AIR.defaultBlockState(), false);
        scene.idle(80);

        lesson.caption(3, impact, PonderPalette.RED, 105);
        scene.idle(115);

        // Restore floor and show linked safe mount on Wellhead Flange + Borehole Casing.
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                scene.world().setBlock(impact.offset(dx, 0, dz), Blocks.STONE.defaultBlockState(), false);
        scene.world().hideSection(select.position(button), Direction.WEST);
        scene.world().setBlock(impact, PacerBlocks.BOREHOLE_CASING.get().defaultBlockState(), false);
        lesson.reveal(select.fromTo(impact.above(), breech.below(2)), Direction.UP);
        lesson.reveal(select.fromTo(breech.below().north(), breech.below().south()), Direction.DOWN);
        scene.effects().indicateSuccess(breech.below());
        lesson.outline(select.fromTo(breech.below(), breech), PonderPalette.GREEN, "linked_safe", 100);
        lesson.caption(4, breech.below(), PonderPalette.GREEN, 115);
        scene.idle(125);

        lesson.hand(breech, 50);
        lesson.caption(5, breech, PonderPalette.OUTPUT, 115);
        scene.idle(125);
        scene.markAsFinished();
    }
}
