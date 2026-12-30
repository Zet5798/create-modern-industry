package com.zet.modernindustry.client.ponder;

import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.zet.modernindustry.datagen.PacerStories;
import com.zet.modernindustry.power.pacer.CavityValidator;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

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
        // Ponder uses GUI pixels. Keep the top of tall rigs above the control bar
        // and inside the frame even at the minimum 240-pixel GUI height.
        float fit = Math.min(1f, Minecraft.getInstance().getWindow().getGuiScaledHeight() / 352f);
        scene.scaleSceneView(zoom * fit);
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

    /** Excavate the visible back half of the 7-block deposit, one layer at a time. */
    void mineCutaway(BlockPos center) {
        scene.effects().emitParticles(util.vector().centerOf(center),
                scene.effects().simpleParticleEmitter(ParticleTypes.SPLASH, new Vec3(0, .1, 0)), .6f, 35);
        for (int y = 2; y >= -2; y--) {
            for (int x = -2; x <= 2; x++)
                for (int z = 0; z <= 2; z++)
                    if (CavityValidator.minedCell(x, y, z, 3))
                        scene.world().setBlock(center.offset(x, y, z), Blocks.AIR.defaultBlockState(), false);
            scene.idle(7);
        }
    }

    void fillTank(BlockPos pos, Fluid fluid) {
        scene.world().modifyBlockEntity(pos, FluidTankBlockEntity.class,
                be -> be.getTankInventory().fill(new FluidStack(fluid, 5000), FluidAction.EXECUTE));
    }

    void item(BlockPos pos, ItemLike item) {
        scene.overlay().showControls(util.vector().topOf(pos), Pointing.DOWN, 42).withItem(new ItemStack(item));
    }

    void caption(int number, BlockPos pos, PonderPalette color, int ticks) {
        scene.overlay().showOutlineWithText(util.select().position(pos), ticks)
                .attachKeyFrame().colored(color).text(story.caption(number))
                .pointAt(util.vector().centerOf(pos));
    }

    void caption(int number, Selection selection, BlockPos anchor, PonderPalette color, int ticks) {
        scene.overlay().showOutlineWithText(selection, ticks)
                .attachKeyFrame().colored(color).text(story.caption(number))
                .pointAt(util.vector().centerOf(anchor));
    }

    void outline(Selection selection, PonderPalette color, Object slot, int ticks) {
        scene.overlay().showOutline(color, slot, selection, ticks);
    }

    void outline(BlockPos pos, PonderPalette color, Object slot, int ticks) {
        scene.overlay().showOutline(color, slot, util.select().position(pos), ticks);
    }

    void line(BlockPos from, BlockPos to, PonderPalette color, int ticks) {
        scene.overlay().showBigLine(color, util.vector().centerOf(from), util.vector().centerOf(to), ticks);
    }

    void wrench(BlockPos pos, int ticks) {
        scene.overlay().showControls(util.vector().topOf(pos), Pointing.DOWN, ticks)
                .rightClick().withItem(com.simibubi.create.AllItems.WRENCH.asStack());
    }

    void hand(BlockPos pos, int ticks) {
        scene.overlay().showControls(util.vector().topOf(pos), Pointing.DOWN, ticks).rightClick();
    }
}
