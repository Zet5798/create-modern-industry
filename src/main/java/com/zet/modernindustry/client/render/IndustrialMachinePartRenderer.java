package com.zet.modernindustry.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import com.zet.modernindustry.machine.IndustrialMachineBlock;
import com.zet.modernindustry.machine.IndustrialMachineBlockEntity;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Shared client-only renderer base for overhead Create contraption actors.
 *
 * <p>Uses standard NeoForge {@link IClientFluidTypeExtensions} (compatible
 * across Create 6.0.4–6.0.10+), real world light sampling, Create-matched
 * rotating shaft stubs, and an expanded render bounding box reaching 2 blocks
 * below so pistons, dipping chains, electrodes and rotors never frustum-cull.</p>
 */
public abstract class IndustrialMachinePartRenderer<T extends IndustrialMachineBlockEntity>
        extends SafeBlockEntityRenderer<T> {

    @Override
    public AABB getRenderBoundingBox(T blockEntity) {
        BlockPos pos = blockEntity.getBlockPos();
        return new AABB(pos.getX() - 1, pos.getY() - 2, pos.getZ() - 1,
                pos.getX() + 2, pos.getY() + 1, pos.getZ() + 2);
    }

    @Override
    protected void renderSafe(T be, float partialTicks, PoseStack ms, MultiBufferSource bufferSource, int light,
            int overlay) {
        BlockState state = be.getBlockState();
        if (!state.hasProperty(IndustrialMachineBlock.FACING)
                || !state.hasProperty(HorizontalAxisKineticBlock.HORIZONTAL_AXIS)) {
            return;
        }
        Direction facing = state.getValue(IndustrialMachineBlock.FACING);
        Direction.Axis axis = state.getValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS);
        int worldLight = resolveLight(be, facing, light);

        renderShaftStubs(be, state, axis, ms, bufferSource, worldLight, overlay);

        boolean active = be.isActivelyProcessing();
        float progress = be.getWorkProgress();
        float time = 0.0f;
        if (be.getLevel() != null)
            time = (be.getLevel().getGameTime() % 72000L) + partialTicks;

        renderContents(be, state, facing, partialTicks, progress, time, active, ms, bufferSource, worldLight, overlay);
    }

    protected int resolveLight(T be, Direction facing, int providedLight) {
        if (be.getLevel() == null)
            return providedLight;
        int below = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().below());
        if (below != 0)
            return below;
        int self = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos());
        if (self != 0)
            return self;
        return LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().relative(facing));
    }

    protected void renderShaftStubs(T be, BlockState state, Direction.Axis axis, PoseStack ms,
            MultiBufferSource bufferSource, int light, int overlay) {
        Direction positive = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        Direction negative = positive.getOpposite();
        float angle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), axis);
        var consumer = bufferSource.getBuffer(RenderType.solid());
        for (Direction dir : new Direction[] { positive, negative }) {
            SuperByteBuffer stub = CachedBuffers.partialFacing(ModPartialModels.SHAFT_STUB, state, dir);
            KineticBlockEntityRenderer.kineticRotationTransform(stub, be, axis, angle, light);
            stub.overlay(overlay).renderInto(ms, consumer);
        }
    }

    protected abstract void renderContents(T be, BlockState state, Direction facing, float partialTicks,
            float progress, float time, boolean active, PoseStack ms, MultiBufferSource bufferSource, int light,
            int overlay);

    protected void applyFacingRotation(PoseStack ms, Direction facing) {
        ms.translate(0.5, 0.0, 0.5);
        float yRot = switch (facing) {
            case NORTH -> 0.0f;
            case EAST -> -90.0f;
            case SOUTH -> 180.0f;
            case WEST -> 90.0f;
            default -> 0.0f;
        };
        ms.mulPose(Axis.YP.rotationDegrees(yRot));
        ms.translate(-0.5, 0.0, -0.5);
    }

    /** Draws a vertical tiled partial stretching cleanly from {@code yTop} down to {@code yBottom}. */
    protected void renderVerticalSpan(PartialModel partial, BlockState state, float yTop, float yBottom,
            PoseStack ms, MultiBufferSource bufferSource, int light, int overlay) {
        float span = yTop - yBottom;
        if (span <= 0.01f)
            return;
        ms.pushPose();
        ms.translate(0.0f, yBottom, 0.0f);
        ms.scale(1.0f, span, 1.0f);
        CachedBuffers.partial(partial, state)
                .light(light)
                .overlay(overlay)
                .renderInto(ms, bufferSource.getBuffer(RenderType.solid()));
        ms.popPose();
    }

    protected void renderHangingItem(ItemStack stack, float x, float y, float z, float scale, float rotY,
            PoseStack ms, MultiBufferSource bufferSource, int light, int overlay) {
        if (stack.isEmpty())
            return;
        ms.pushPose();
        ms.translate(x, y, z);
        ms.mulPose(Axis.YP.rotationDegrees(rotY));
        ms.scale(scale, scale, scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(
                stack, ItemDisplayContext.FIXED, light, overlay, ms, bufferSource,
                Minecraft.getInstance().level, 0);
        ms.popPose();
    }

    protected void renderFluid(FluidStack stack, float x1, float y1, float z1, float x2, float y2, float z2,
            PoseStack ms, MultiBufferSource bufferSource, int light) {
        FluidBoxRenderer.renderFluid(stack, x1, y1, z1, x2, y2, z2, ms, bufferSource, light);
    }
}
