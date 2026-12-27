package com.zet.modernindustry.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zet.modernindustry.machine.electrorefining.ElectrorefiningCellBlockEntity;

import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Overhead Electrorefining Hoist renderer: unspools an iron chain lowering the
 * copper dipping cradle — WITH the player's actual crushed ore inside it —
 * straight down into the Basin's liquid bath 2 blocks below, then swaps to the
 * gleaming refined ingot as the chain hoists back up.
 */
public class ElectrorefiningCellRenderer extends IndustrialMachinePartRenderer<ElectrorefiningCellBlockEntity> {

    @Override
    protected void renderContents(ElectrorefiningCellBlockEntity be, BlockState state, Direction facing,
            float partialTicks, float progress, float time, boolean active, PoseStack ms,
            MultiBufferSource bufferSource, int light, int overlay) {
        ms.pushPose();
        applyFacingRotation(ms, facing);

        // 3-phase dipping curve: 0..0.30 lower, 0.30..0.72 submerged electrolysis, 0.72..1.00 hoist up.
        float depth = 0.0f;
        float sway = 0.0f;
        if (progress > 0.0f) {
            if (progress < 0.30f) {
                float t = progress / 0.30f;
                depth = t * t * (3.0f - 2.0f * t) * 1.48f;
            } else if (progress < 0.72f) {
                depth = 1.48f + Mth.sin(time * 0.25f) * 0.04f;
                sway = Mth.sin(time * 0.18f) * 2.5f;
            } else {
                float t = (progress - 0.72f) / 0.28f;
                depth = (1.0f - t * t * (3.0f - 2.0f * t)) * 1.48f;
            }
        }
        float cradleY = 0.05f - depth;

        // Unspool continuous chain from winding drum (y=0.72) straight down to cradle crossbar.
        renderVerticalSpan(ModPartialModels.HOIST_CHAIN, state, 0.72f, cradleY + 0.44f,
                ms, bufferSource, light, overlay);

        ms.pushPose();
        ms.translate(0.0f, cradleY, 0.0f);
        CachedBuffers.partial(ModPartialModels.ELECTROREFINING_CELL_ELECTRODES, state)
                .rotateCenteredDegrees(sway, Direction.Axis.Z)
                .light(light)
                .overlay(overlay)
                .renderInto(ms, bufferSource.getBuffer(RenderType.solid()));

        // Render the real dipping item inside the copper cradle (transforms into refined ingot at 70%!).
        ItemStack shown = progress >= 0.70f ? be.getActiveDisplayOutput() : be.getActiveDisplayInput();
        if (shown.isEmpty())
            shown = be.getActiveDisplayInput();
        if (!shown.isEmpty()) {
            renderHangingItem(shown, 0.5f, 0.24f, 0.5f, 0.38f, (time * 0.8f) % 360.0f,
                    ms, bufferSource, light, overlay);
        }
        ms.popPose();
        ms.popPose();
    }
}
