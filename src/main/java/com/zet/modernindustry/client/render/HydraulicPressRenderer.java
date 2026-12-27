package com.zet.modernindustry.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zet.modernindustry.machine.hydraulicpress.HydraulicPressBlockEntity;

import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Overhead Hydraulic Press renderer: plunges its heavy hazard-striped ram and
 * continuous piston shaft down across the 1-block air gap to physically strike
 * items on the Belt, Depot or Basin 2 blocks below; renders its live fluid
 * buffer inside the rear glass cylinder.
 */
public class HydraulicPressRenderer extends IndustrialMachinePartRenderer<HydraulicPressBlockEntity> {

    @Override
    protected void renderContents(HydraulicPressBlockEntity be, BlockState state, Direction facing,
            float partialTicks, float progress, float time, boolean active, PoseStack ms,
            MultiBufferSource bufferSource, int light, int overlay) {
        ms.pushPose();
        applyFacingRotation(ms, facing);

        // Travel down across the air gap right onto the Belt/Depot/Basin surface (y = -1.16 max stroke).
        float drop = 0.0f;
        if (progress > 0.0f) {
            float punch = progress < 0.72f ? (progress / 0.72f) : (1.0f - (progress - 0.72f) / 0.28f);
            float eased = punch * punch;
            drop = Mth.clamp(eased, 0.0f, 1.0f) * 1.18f;
        }
        float headY = 0.02f - drop;
        // Continuous piston shaft from inside crown (0.65) down onto top of ram head.
        renderVerticalSpan(ModPartialModels.VERTICAL_PISTON_SHAFT, state, 0.65f, headY + 0.28f,
                ms, bufferSource, light, overlay);

        ms.pushPose();
        ms.translate(0.0f, headY, 0.0f);
        CachedBuffers.partial(ModPartialModels.HYDRAULIC_PRESS_HEAD, state)
                .light(light)
                .overlay(overlay)
                .renderInto(ms, bufferSource.getBuffer(RenderType.solid()));
        ms.popPose();

        // Live pressurized fluid level in rear glass buffer cylinder.
        var tank = be.getInputTank(0);
        if (tank != null && !tank.isEmpty()) {
            FluidStack fluid = tank.getFluid();
            float fill = Mth.clamp((float) fluid.getAmount() / tank.getCapacity(), 0.12f, 1.0f);
            renderFluid(fluid, 0.37f, 0.46f, 0.92f, 0.63f, 0.46f + fill * 0.40f, 1.01f, ms, bufferSource, light);
        }
        ms.popPose();
    }
}
