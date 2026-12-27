package com.zet.modernindustry.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zet.modernindustry.machine.precisionassembler.AssemblerMotion;
import com.zet.modernindustry.machine.precisionassembler.PrecisionAssemblerBlockEntity;

import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Front pickup line, cross slide and rear lifting table, all driven by recipe work. */
public class PrecisionAssemblerRenderer extends IndustrialMachinePartRenderer<PrecisionAssemblerBlockEntity> {
    private static final float PX = 1f / 16;
    private final AssemblerMotion pose = new AssemblerMotion();

    @Override
    protected void renderContents(PrecisionAssemblerBlockEntity be, BlockState state, Direction facing,
            float partialTicks, float progress, float time, boolean active, PoseStack ms,
            MultiBufferSource bufferSource, int light, int overlay) {
        ms.pushPose();
        applyFacingRotation(ms, facing);
        renderMechanism(be, state, be.assemblyProgress(partialTicks), ms, bufferSource, light, overlay);

        // Two windows share one calibrated sight glass. A full vial spans
        // the complete ruler and a single recipe consumes a quarter of it.
        var tank = be.getInputTank(0);
        if (tank != null && !tank.isEmpty()) {
            float fill = Mth.clamp((float) tank.getFluidAmount() / tank.getCapacity(), 0, 1);
            renderFluid(tank.getFluid(), 3.8f * PX, 13.1f * PX, .61f * PX,
                    (3.8f + 8.4f * fill) * PX, 15.3f * PX, .92f * PX, ms, bufferSource, light);
        }
        ms.popPose();
    }

    /** Shared tool, table and component pass, with the caller providing the camera and lighting. */
    public void renderMechanism(AssemblerMotion.Workpiece parts, BlockState state, float work, PoseStack ms,
            MultiBufferSource bufferSource, int light, int overlay) {
        pose.sample(work, parts.displayedPartCount());
        float x = pose.slideX();
        float z = AssemblerMotion.FRONT_Z + pose.slideZ();

        // Align the screw axis with the front bearings. It reverses when the
        // carriage returns and stops with it if the shaft is stalled.
        var solid = bufferSource.getBuffer(RenderType.solid());
        ms.pushPose();
        ms.translate(0, 0, (1.85f - 8) * PX);
        CachedBuffers.partial(ModPartialModels.PRECISION_ASSEMBLER_SCREW, state)
                .rotateCenteredDegrees(-90 * x, Direction.Axis.X)
                .light(light).overlay(overlay).renderInto(ms, solid);
        ms.popPose();

        ms.pushPose();
        ms.translate(x * PX, 0, 0);
        CachedBuffers.partial(ModPartialModels.PRECISION_ASSEMBLER_ARM, state)
                .light(light).overlay(overlay).renderInto(ms, solid);
        ms.popPose();

        drawPost(state, 8, 13.65f, 4.1f, pose.tableY() - .5f, .62f, ms, bufferSource, light, overlay);
        ms.pushPose();
        ms.translate(0, (pose.tableY() - 2) * PX, 0);
        CachedBuffers.partial(ModPartialModels.PRECISION_ASSEMBLER_JIG, state)
                .light(light).overlay(overlay).renderInto(ms, solid);
        ms.popPose();

        drawPost(state, 8 + x, z, 5.7f, pose.toolY() + 4.8f, .45f, ms, bufferSource, light, overlay);
        ms.pushPose();
        ms.translate(x * PX, pose.toolY() * PX, (z - 8) * PX);
        CachedBuffers.partial(ModPartialModels.PRECISION_ASSEMBLER_SPINDLE, state)
                .light(light).overlay(overlay).renderInto(ms, solid);
        // Close farther on the smaller parts. At full spread, both steel
        // guides still overlap the collet by a quarter pixel.
        float jawTravel = Mth.lerp(pose.opening(), .94f - .29f * pose.step(), 1.4f);
        for (int side = -1; side <= 1; side += 2) {
            ms.pushPose();
            ms.translate(side * jawTravel * PX, 0, 0);
            CachedBuffers.partial(ModPartialModels.PRECISION_ASSEMBLER_JAW, state)
                    .rotateCenteredDegrees(side < 0 ? 180 : 0, Direction.Axis.Y)
                    .light(light).overlay(overlay).renderInto(ms, solid);
            ms.popPose();
        }
        ms.popPose();

        // Keep the entire mechanism in motion. Skip tiny item models outside
        // inspection range. JEI and virtual Ponder worlds always get full detail.
        if (parts instanceof PrecisionAssemblerBlockEntity head) {
            var client = Minecraft.getInstance();
            var pos = head.getBlockPos();
            if (head.getLevel() == client.level && !head.isPonderPreviewActive()
                    && (client.player == null || !client.player.isScoping())
                    && client.gameRenderer.getMainCamera().getPosition().distanceToSqr(
                            pos.getX() + .5, pos.getY() - .5, pos.getZ() + .5) > 24 * 24)
                return;
        }

        // Draw all solid parts before requesting item and translucent buffers.
        if (work < AssemblerMotion.JOIN) {
            for (int i = 0; i < pose.seatedParts(); i++)
                part(parts.getAssemblyPart(i), 8 + AssemblerMotion.seatX(i),
                        pose.tableY() + AssemblerMotion.seatHeight(i), AssemblerMotion.TABLE_Z,
                        74, 5.2f - i * .72f, ms, bufferSource, light, overlay);
            if (pose.holding())
                part(parts.getAssemblyPart(pose.step()), 8 + x, pose.toolY(), z, pose.tilt(),
                        5.2f - pose.step() * .72f, ms, bufferSource, light, overlay);
        } else if (pose.showOutput()) {
            float lift = (float) Mth.smoothstep(Mth.clamp((work - AssemblerMotion.JOIN) / .076f, 0f, 1f));
            float slide = Math.min(1, pose.delivery() * 1.8f);
            float drop = Math.max(0, (pose.delivery() - .55f) / .45f);
            part(parts.getActiveDisplayOutput(), 8, -9.5f + 2.4f * lift - 11.6f * drop * drop,
                    Mth.lerp(slide, AssemblerMotion.TABLE_Z, AssemblerMotion.FRONT_Z),
                    74 - 56 * lift, 5.2f + 1.45f * lift, ms, bufferSource, light, overlay);
        }
    }

    private void drawPost(BlockState state, float x, float z, float top, float bottom, float width,
            PoseStack ms, MultiBufferSource buffers, int light, int overlay) {
        ms.pushPose();
        ms.translate(x * PX, 0, z * PX);
        ms.scale(width, 1, width);
        ms.translate(-.5f, 0, -.5f);
        renderVerticalSpan(ModPartialModels.VERTICAL_PISTON_SHAFT, state, top * PX, bottom * PX,
                ms, buffers, light, overlay);
        ms.popPose();
    }

    private void part(ItemStack stack, float x, float y, float z, float pitch, float size,
            PoseStack ms, MultiBufferSource buffers, int light, int overlay) {
        if (stack.isEmpty())
            return;
        ms.pushPose();
        ms.translate(x * PX, y * PX, z * PX);
        ms.mulPose(Axis.XP.rotationDegrees(pitch));
        renderHangingItem(stack, 0, 0, 0, size * PX, 0, ms, buffers, light, overlay);
        ms.popPose();
    }
}
