package com.zet.modernindustry.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import com.zet.modernindustry.power.ReactionVatBlock;
import com.zet.modernindustry.power.ReactionVatBlockEntity;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Renders the continuous open-pool liquids inside each connected
 * {@link ReactionVatBlock}: finished cooled liquid pools below while incoming
 * hot fluid/vapor floats above with gentle live ripples while cooling.
 */
public class ReactionVatRenderer extends SafeBlockEntityRenderer<ReactionVatBlockEntity> {

    private static final float WALL_INSET = 2.0f / 16.0f;
    private static final float FLOOR_Y = 2.05f / 16.0f;
    private static final float MAX_FLUID_Y = 14.2f / 16.0f;

    @Override
    protected void renderSafe(ReactionVatBlockEntity be, float partialTicks, PoseStack ms,
            MultiBufferSource bufferSource, int light, int overlay) {
        ReactionVatBlockEntity controller = be.getControllerBE();
        if (controller == null)
            return;
        float outFrac = controller.getOutputFillFraction();
        float inFrac = controller.getInputFillFraction();
        if (outFrac <= 0.001f && inFrac <= 0.001f)
            return;

        BlockState state = be.getBlockState();
        float x1 = state.hasProperty(ReactionVatBlock.WEST) && state.getValue(ReactionVatBlock.WEST) ? WALL_INSET : 0.0f;
        float x2 = state.hasProperty(ReactionVatBlock.EAST) && state.getValue(ReactionVatBlock.EAST) ? 1.0f - WALL_INSET : 1.0f;
        float z1 = state.hasProperty(ReactionVatBlock.NORTH) && state.getValue(ReactionVatBlock.NORTH) ? WALL_INSET : 0.0f;
        float z2 = state.hasProperty(ReactionVatBlock.SOUTH) && state.getValue(ReactionVatBlock.SOUTH) ? 1.0f - WALL_INSET : 1.0f;

        int worldLight = light;
        if (be.getLevel() != null) {
            BlockPos pos = be.getBlockPos();
            int sampled = LevelRenderer.getLightColor(be.getLevel(), pos.above());
            worldLight = sampled != 0 ? sampled : LevelRenderer.getLightColor(be.getLevel(), pos);
        }

        float totalHeight = MAX_FLUID_Y - FLOOR_Y;
        float combined = Math.min(1.0f, outFrac + inFrac);
        float outHeight = totalHeight * (combined > 0.0f ? (outFrac / Math.max(1.0f, outFrac + inFrac)) : 0.0f);
        float inHeight = totalHeight * (combined > 0.0f ? (inFrac / Math.max(1.0f, outFrac + inFrac)) : 0.0f);

        float wave = 0.0f;
        if (be.getLevel() != null && controller.getCoolingTier() != ReactionVatBlockEntity.CoolingTier.NONE) {
            float t = (be.getLevel().getGameTime() % 72000L) + partialTicks;
            float phase = (be.getBlockPos().getX() * 0.7f + be.getBlockPos().getZ() * 0.9f);
            wave = (float) Math.sin(t * 0.12f + phase) * (0.35f / 16.0f);
        }

        float yCursor = FLOOR_Y;
        if (outFrac > 0.001f) {
            float h = Math.max(0.03f, outHeight);
            float yTop = Math.min(MAX_FLUID_Y, yCursor + h + (inFrac <= 0.001f ? wave : 0.0f));
            var outFluid = controller.getOutputFluid();
            if (!outFluid.isEmpty()) {
                FluidBoxRenderer.renderFluid(outFluid, x1, yCursor, z1, x2, yTop, z2, ms, bufferSource, worldLight);
            }
            yCursor = yTop;
        }
        if (inFrac > 0.001f && yCursor < MAX_FLUID_Y - 0.005f) {
            float h = Math.max(0.03f, inHeight);
            float yTop = Math.min(MAX_FLUID_Y, Math.max(yCursor + 0.02f, yCursor + h + wave));
            var inFluid = controller.getInputFluid();
            if (!inFluid.isEmpty()) {
                FluidBoxRenderer.renderFluid(inFluid, x1, yCursor, z1, x2, yTop, z2, ms, bufferSource, worldLight);
            }
        }
    }
}
