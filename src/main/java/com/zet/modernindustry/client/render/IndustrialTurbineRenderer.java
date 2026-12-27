package com.zet.modernindustry.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import com.zet.modernindustry.power.IndustrialTurbineBlock;
import com.zet.modernindustry.power.IndustrialTurbineBlockEntity;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Renders the spinning brass turbine rotor wheel, Create-matched output shaft
 * stub, and a solid brass-framed status bezel (no translucent fluid z-fighting).
 */
public class IndustrialTurbineRenderer extends SafeBlockEntityRenderer<IndustrialTurbineBlockEntity> {

    @Override
    protected void renderSafe(IndustrialTurbineBlockEntity be, float partialTicks, PoseStack ms,
            MultiBufferSource bufferSource, int light, int overlay) {
        BlockState state = be.getBlockState();
        if (!state.hasProperty(IndustrialTurbineBlock.FACING))
            return;
        Direction facing = state.getValue(IndustrialTurbineBlock.FACING);
        Direction.Axis axis = facing.getAxis();
        int worldLight = be.getLevel() != null
                ? LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().relative(facing))
                : light;
        if (worldLight == 0)
            worldLight = light;

        float angle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), axis);
        var consumer = bufferSource.getBuffer(RenderType.solid());

        SuperByteBuffer stub = CachedBuffers.partialFacing(ModPartialModels.SHAFT_STUB, state, facing);
        KineticBlockEntityRenderer.kineticRotationTransform(stub, be, axis, angle, worldLight);
        stub.overlay(overlay).renderInto(ms, consumer);

        SuperByteBuffer rotor = CachedBuffers.partialFacing(ModPartialModels.TURBINE_ROTOR, state, facing);
        KineticBlockEntityRenderer.kineticRotationTransform(rotor, be, axis, angle * 1.5f, worldLight);
        rotor.overlay(overlay).renderInto(ms, consumer);

        // Solid brass-framed top status bezel (green = running, amber = starved).
        PartialModel bezel = be.getStatus() == IndustrialTurbineBlockEntity.Status.RUNNING
                ? ModPartialModels.STATUS_BEZEL_GREEN
                : ModPartialModels.STATUS_BEZEL_AMBER;
        int bezelLight = be.getStatus() == IndustrialTurbineBlockEntity.Status.RUNNING ? 0xF000F0 : worldLight;
        ms.pushPose();
        ms.translate(0.0f, 13.5f / 16.0f, 0.0f);
        CachedBuffers.partial(bezel, state)
                .light(bezelLight)
                .overlay(overlay)
                .renderInto(ms, consumer);
        ms.popPose();
    }
}
