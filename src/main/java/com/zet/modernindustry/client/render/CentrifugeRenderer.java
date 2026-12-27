package com.zet.modernindustry.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zet.modernindustry.machine.centrifuge.CentrifugeBlockEntity;

import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Overhead Centrifuge Spinner renderer: lowers a central steel spindle and
 * 4-blade perforated brass/iron basket into the Basin 2 blocks below, spinning
 * proportionally to {@code |speed|}.
 */
public class CentrifugeRenderer extends IndustrialMachinePartRenderer<CentrifugeBlockEntity> {

    @Override
    protected void renderContents(CentrifugeBlockEntity be, BlockState state, Direction facing,
            float partialTicks, float progress, float time, boolean active, PoseStack ms,
            MultiBufferSource bufferSource, int light, int overlay) {
        boolean hasBasin = be.hasBasinBelow() || be.isPonderPreviewActive();
        float basketY = hasBasin ? -1.38f : -0.30f;

        renderVerticalSpan(ModPartialModels.VERTICAL_PISTON_SHAFT, state, 0.56f, basketY + 0.12f,
                ms, bufferSource, light, overlay);

        float degrees = active ? (time * be.getSpeed() * 1.15f) % 360.0f : 0.0f;
        ms.pushPose();
        ms.translate(0.0f, basketY, 0.0f);
        CachedBuffers.partial(ModPartialModels.CENTRIFUGE_DRUM, state)
                .rotateCenteredDegrees(degrees, Direction.Axis.Y)
                .light(light)
                .overlay(overlay)
                .renderInto(ms, bufferSource.getBuffer(RenderType.solid()));
        ms.popPose();
    }
}
