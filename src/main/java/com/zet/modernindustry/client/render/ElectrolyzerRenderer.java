package com.zet.modernindustry.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zet.modernindustry.machine.electrolyzer.ElectrolyzerBlockEntity;

import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Overhead Electrolyzer Head renderer: extends twin copper & iron electrodes
 * straight down across the air gap into the Create Basin below, streaming
 * rising bubbles along the submerged rods while splitting water/brine.
 */
public class ElectrolyzerRenderer extends IndustrialMachinePartRenderer<ElectrolyzerBlockEntity> {

    @Override
    protected void renderContents(ElectrolyzerBlockEntity be, BlockState state, Direction facing,
            float partialTicks, float progress, float time, boolean active, PoseStack ms,
            MultiBufferSource bufferSource, int light, int overlay) {
        ms.pushPose();
        applyFacingRotation(ms, facing);

        // Extend deeply into the Basin liquid when a Basin sits 2 blocks below (or in Ponder preview).
        boolean hasBasin = be.hasBasinBelow() || be.isPonderPreviewActive();
        float bottomY = hasBasin ? -1.42f : -0.18f;
        renderVerticalSpan(ModPartialModels.ELECTROLYZER_ELECTRODES, state, 0.42f, bottomY,
                ms, bufferSource, light, overlay);

        if (active) {
            float rise = ((time * 0.055f) % 1.0f) * 1.15f;
            float pulse = 0.5f + 0.5f * Mth.sin(time * 0.45f);
            int g = Mth.floor(210 + 45 * pulse);
            int b = Mth.floor(230 + 25 * pulse);
            ms.pushPose();
            ms.translate(0.0f, -1.35f + rise, 0.0f);
            CachedBuffers.partial(ModPartialModels.ELECTROLYZER_BUBBLES, state)
                    .color(190, g, b, 255)
                    .light(light)
                    .overlay(overlay)
                    .renderInto(ms, bufferSource.getBuffer(RenderType.solid()));
            ms.popPose();
        }
        ms.popPose();
    }
}
