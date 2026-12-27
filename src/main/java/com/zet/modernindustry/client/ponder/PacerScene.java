package com.zet.modernindustry.client.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.zet.modernindustry.datagen.PacerStories;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** Shared camera and overlay rhythm for the PACER cutaways. */
final class PacerScene {
    private final PacerStories story;
    private final SceneBuildingUtil util;
    final CreateSceneBuilder scene;

    PacerScene(PacerStories story, SceneBuilder builder, SceneBuildingUtil util, int size, float zoom, float offset) {
        this.story = story;
        this.util = util;
        scene = new CreateSceneBuilder(builder);
        scene.title(story.id, story.title);
        scene.configureBasePlate(0, 0, size);
        scene.scaleSceneView(zoom);
        scene.setSceneOffsetY(offset);
        scene.showBasePlate();
        scene.idle(8);
    }

    void reveal(Selection blocks, Direction from) {
        scene.world().showSection(blocks, from);
        scene.idle(12);
    }

    void reveal(BlockPos block) {
        reveal(util.select().position(block), Direction.DOWN);
    }

    void item(BlockPos pos, ItemLike item) {
        scene.overlay().showControls(util.vector().topOf(pos), Pointing.DOWN, 42).withItem(new ItemStack(item));
    }

    void caption(int number, BlockPos pos, PonderPalette color, int ticks) {
        scene.overlay().showOutlineWithText(util.select().position(pos), ticks)
                .attachKeyFrame().colored(color).text(story.caption(number))
                .pointAt(util.vector().centerOf(pos)).placeNearTarget();
    }
}
