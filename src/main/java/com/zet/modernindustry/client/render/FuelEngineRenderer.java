package com.zet.modernindustry.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import com.zet.modernindustry.power.FuelEngineBlock;
import com.zet.modernindustry.power.FuelEngineBlockEntity;
import com.zet.modernindustry.power.FuelEngineBlockEntity.FuelMode;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Renders the rotating output shaft, rear brass flywheel, live fuel
 * sight-glass cylinder, and solid brass-framed status bezel on {@link FuelEngineBlock}.
 */
public class FuelEngineRenderer extends SafeBlockEntityRenderer<FuelEngineBlockEntity> {

    private static final Direction[] DIRECTIONS = Direction.values();

    @Override
    public AABB getRenderBoundingBox(FuelEngineBlockEntity engine) {
        return new AABB(engine.getBlockPos()).inflate(1);
    }

    @Override
    protected void renderSafe(FuelEngineBlockEntity be, float partialTicks, PoseStack ms,
            MultiBufferSource bufferSource, int light, int overlay) {
        BlockState state = be.getBlockState();
        if (!state.hasProperty(FuelEngineBlock.FACING))
            return;
        Direction facing = state.getValue(FuelEngineBlock.FACING);
        Direction.Axis axis = facing.getAxis();
        int worldLight = be.getLevel() != null
                ? LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos())
                : light;
        if (worldLight == 0)
            worldLight = light;

        float angle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), axis);
        var consumer = bufferSource.getBuffer(RenderType.solid());

        SuperByteBuffer stub = CachedBuffers.partialFacing(ModPartialModels.SHAFT_STUB, state, facing);
        KineticBlockEntityRenderer.kineticRotationTransform(stub, be, axis, angle, worldLight);
        stub.overlay(overlay).renderInto(ms, consumer);

        SuperByteBuffer flywheel = CachedBuffers.partialFacing(ModPartialModels.FUEL_ENGINE_FLYWHEEL, state, facing);
        KineticBlockEntityRenderer.kineticRotationTransform(flywheel, be, axis, angle, worldLight);
        flywheel.overlay(overlay).renderInto(ms, consumer);

        // Opposed pistons share a crank throw, a quarter turn apart from the other axis.
        for (Direction side : DIRECTIONS) {
            int bit = FuelEngineBlockEntity.bit(side);
            if ((be.getCylinderMask() & bit) == 0)
                continue;
            double phase = side.getAxis().isVertical() ? 0 : Math.PI / 2;
            if (side.getAxisDirection() == Direction.AxisDirection.NEGATIVE)
                phase += Math.PI;
            boolean firing = be.getFuelMode() == FuelMode.SYNTHETIC && be.getSpeed() != 0;
            double stroke = firing ? Math.sin(angle + phase) * 1.95 / 16 : 0;
            ms.pushPose();
            ms.translate(.5 + side.getStepX(), .5 + side.getStepY(), .5 + side.getStepZ());
            ms.mulPose(side.getRotation());
            ms.translate(-.5, -1.5, -.5);
            if (side != Direction.DOWN)
                CachedBuffers.partial(ModPartialModels.ENGINE_MOUNT, state)
                        .light(worldLight).overlay(overlay).renderInto(ms, consumer);
            ms.translate(0, 1 + stroke, 0);
            int pistonLight = firing && (be.getIntakeMask() & bit) != 0 ? 0xF000F0 : worldLight;
            CachedBuffers.partial(ModPartialModels.ENGINE_PISTON, state)
                    .light(pistonLight).overlay(overlay).renderInto(ms, consumer);
            ms.popPose();
        }

        // Solid brass-framed top status bezel (green = liquid fuel, blue = gas buffer, off = empty).
        PartialModel bezel = switch (be.getFuelMode()) {
            case SYNTHETIC -> ModPartialModels.STATUS_BEZEL_GREEN;
            case HYDROGEN -> ModPartialModels.STATUS_BEZEL_BLUE;
            case EMPTY -> ModPartialModels.STATUS_BEZEL_OFF;
        };
        int bezelLight = be.getFuelMode() == FuelMode.EMPTY ? worldLight : 0xF000F0;
        ms.pushPose();
        ms.translate(0.0f, 13.5f / 16.0f, 0.0f);
        CachedBuffers.partial(bezel, state)
                .light(bezelLight)
                .overlay(overlay)
                .renderInto(ms, consumer);
        ms.popPose();

        // Switching to the translucent layer can end the solid buffer. Draw the fluid last.
        FluidStack fuel = be.getStoredFluid();
        if (!fuel.isEmpty()) {
            float frac = Math.min(1.0f, fuel.getAmount() / (float) FuelEngineBlockEntity.TANK_CAPACITY);
            float yMin = 3.5f / 16.0f;
            float yMax = yMin + (7.5f / 16.0f) * frac;
            FluidBoxRenderer.renderFluid(fuel,
                    3.2f / 16.0f, yMin, 3.2f / 16.0f,
                    12.8f / 16.0f, yMax, 12.8f / 16.0f,
                    ms, bufferSource, worldLight);
        }
    }
}
