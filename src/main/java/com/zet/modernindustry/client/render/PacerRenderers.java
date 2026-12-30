package com.zet.modernindustry.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import com.zet.modernindustry.power.pacer.CavityDissolverBlock;
import com.zet.modernindustry.power.pacer.CavityDissolverBlockEntity;
import com.zet.modernindustry.power.pacer.GasScrubberBlock;
import com.zet.modernindustry.power.pacer.GasScrubberBlockEntity;
import com.zet.modernindustry.power.pacer.MegaTurbineBlock;
import com.zet.modernindustry.power.pacer.MegaTurbineBlockEntity;
import com.zet.modernindustry.power.pacer.MegaTurbineShaftBlock;
import com.zet.modernindustry.power.pacer.MegaTurbineShaftBlockEntity;
import com.zet.modernindustry.power.pacer.PacerConsoleBlock;
import com.zet.modernindustry.power.pacer.PacerConsoleBlockEntity;
import com.zet.modernindustry.power.pacer.PacerPortBlockEntity;
import com.zet.modernindustry.power.pacer.PressureReliefValveBlockEntity;
import com.zet.modernindustry.registry.PacerBlocks;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;

import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Visuals only. The console owns the timing and commits every transaction. */
public final class PacerRenderers {
    private static final int LIT = 0xF000F0;
    private static final float PX = 1f / 16;

    private PacerRenderers() {}

    private static void faceNorthModel(PoseStack pose, Direction front) {
        pose.translate(.5, 0, .5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - front.toYRot()));
        pose.translate(-.5, 0, -.5);
    }

    private static void shaft(KineticBlockEntity be, Direction face, float angle, PoseStack pose,
            VertexConsumer solid, int light, int overlay) {
        var stub = CachedBuffers.partialFacing(ModPartialModels.SHAFT_STUB, be.getBlockState(), face);
        KineticBlockEntityRenderer.kineticRotationTransform(stub, be, face.getAxis(), angle, light);
        stub.overlay(overlay).renderInto(pose, solid);
    }

    public static final class Port extends SafeBlockEntityRenderer<PacerPortBlockEntity> {
        @Override
        public AABB getRenderBoundingBox(PacerPortBlockEntity be) {
            AABB port = new AABB(be.getBlockPos());
            return shouldRenderOffScreen(be) && be.dropProgress(0) >= 0
                    ? port.expandTowards(0, -Math.max(1, be.dropDistance()), 0) : port;
        }

        // Minecraft decides which renderers survive section culling when it builds the
        // section, before a pulse can begin. Keep breeches eligible, then cull by distance.
        @Override
        public boolean shouldRenderOffScreen(PacerPortBlockEntity be) {
            return be.getBlockState().is(PacerBlocks.DROP_BREECH.get());
        }

        @Override
        public boolean shouldRender(PacerPortBlockEntity be, Vec3 camera) {
            int range = getViewDistance();
            return getRenderBoundingBox(be).distanceToSqr(camera) < range * range;
        }

        @Override
        protected void renderSafe(PacerPortBlockEntity be, float partialTick, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            BlockState state = be.getBlockState();
            boolean breech = state.is(PacerBlocks.DROP_BREECH.get());
            if (!breech && !state.is(PacerBlocks.BLAST_VALVE.get()))
                return;
            var solid = buffers.getBuffer(RenderType.solid());
            PartialModel leaf = breech ? ModPartialModels.DROP_BREECH_HATCH : ModPartialModels.BLAST_VALVE_GATE;
            float travel = breech ? be.shutter(partialTick) * 3.93f : be.openProgress(partialTick) * 3.31f;
            for (int side = -1; side <= 1; side += 2) {
                pose.pushPose();
                pose.translate(side * travel * PX, 0, 0);
                CachedBuffers.partial(leaf, state)
                        .rotateCenteredDegrees(side > 0 ? 180 : 0, breech ? Direction.Axis.Y : Direction.Axis.Z)
                        .light(light).overlay(overlay).renderInto(pose, solid);
                pose.popPose();
            }

            // No second entity, item or tick clock. Resume at the synchronized
            // position after a reload and pause in place when the cycle stops.
            if (!breech)
                return;
            float progress = be.dropProgress(partialTick);
            if (progress < 0)
                return;
            pose.pushPose();
            pose.translate(0, -be.dropDistance() * progress * progress, 0);
            PartialModel charge = switch (be.dropTier()) {
                case STANDARD -> ModPartialModels.PACER_CHARGE_STANDARD;
                case HIGH_YIELD -> ModPartialModels.PACER_CHARGE_HIGH_YIELD;
                case CATALYTIC -> ModPartialModels.PACER_CHARGE_CATALYTIC;
            };
            CachedBuffers.partial(charge, state).rotateCenteredDegrees(progress * 270, Direction.Axis.Y)
                    .light(LIT).overlay(overlay).renderInto(pose, solid);
            pose.popPose();
        }
    }

    private static PartialModel modeLight(PacerConsoleBlockEntity console) {
        if (!console.isFormed() || console.armed()) return ModPartialModels.STATUS_BEZEL_AMBER;
        return switch (console.mode()) {
            case STANDBY -> ModPartialModels.STATUS_BEZEL_AMBER;
            case ASSISTED -> ModPartialModels.STATUS_BEZEL_GREEN;
            case MANUAL_CREATE -> ModPartialModels.STATUS_BEZEL_BLUE;
        };
    }

    public static final class Console extends SafeBlockEntityRenderer<PacerConsoleBlockEntity> {
        @Override
        protected void renderSafe(PacerConsoleBlockEntity be, float partialTick, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            var state = be.getBlockState();
            pose.pushPose();
            faceNorthModel(pose, state.getValue(PacerConsoleBlock.FACING));
            pose.translate(4.5f * PX, 10.75f * PX, 2 * PX);
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.translate(-.5, 0, -.5);
            CachedBuffers.partial(modeLight(be), state).light(LIT).overlay(overlay)
                    .renderInto(pose, buffers.getBuffer(RenderType.solid()));
            pose.popPose();
        }
    }

    public static final class CavityDissolver extends SafeBlockEntityRenderer<CavityDissolverBlockEntity> {
        @Override
        protected void renderSafe(CavityDissolverBlockEntity be, float partialTick, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            var state = be.getBlockState();
            Direction.Axis axis = state.getValue(CavityDissolverBlock.HORIZONTAL_AXIS);
            float angle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), axis);
            var solid = buffers.getBuffer(RenderType.solid());
            shaft(be, Direction.get(Direction.AxisDirection.POSITIVE, axis), angle, pose, solid, light, overlay);
            shaft(be, Direction.get(Direction.AxisDirection.NEGATIVE, axis), angle, pose, solid, light, overlay);
            CachedBuffers.partial(ModPartialModels.CAVITY_DISSOLVER_DRILL, state)
                    .rotateCenteredDegrees((float) Math.toDegrees(angle), Direction.Axis.Y)
                    .light(light).overlay(overlay).renderInto(pose, solid);
        }
    }

    public static final class PressureReliefValve extends SafeBlockEntityRenderer<PressureReliefValveBlockEntity> {
        @Override
        public AABB getRenderBoundingBox(PressureReliefValveBlockEntity be) {
            return new AABB(be.getBlockPos()).expandTowards(0, .25, 0);
        }

        @Override
        protected void renderSafe(PressureReliefValveBlockEntity be, float partialTick, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            pose.pushPose();
            pose.translate(0, 4 * PX * be.lift(partialTick), 0);
            CachedBuffers.partial(ModPartialModels.PRESSURE_RELIEF_POPPET, be.getBlockState())
                    .light(be.isVenting() ? LIT : light).overlay(overlay)
                    .renderInto(pose, buffers.getBuffer(RenderType.solid()));
            pose.popPose();
        }
    }

    public static final class GasScrubber extends SafeBlockEntityRenderer<GasScrubberBlockEntity> {
        @Override
        protected void renderSafe(GasScrubberBlockEntity be, float partialTick, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            var state = be.getBlockState();
            Direction suction = state.getValue(GasScrubberBlock.FACING);
            Direction side = suction.getClockWise();
            float angle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), side.getAxis());
            var solid = buffers.getBuffer(RenderType.solid());
            shaft(be, side, angle, pose, solid, light, overlay);
            shaft(be, side.getOpposite(), angle, pose, solid, light, overlay);
            pose.pushPose();
            faceNorthModel(pose, suction);
            CachedBuffers.partial(ModPartialModels.SCRUBBER_FAN, state)
                    .rotateCenteredDegrees((float) Math.toDegrees(angle), Direction.Axis.Z)
                    .light(light).overlay(overlay).renderInto(pose, solid);
            // The scrubber covers the console. Repeat its lamp on the shoulder beside the gas outlet.
            var console = be.console();
            if (console != null) {
                pose.translate(3.35f * PX, 13.5f * PX, 3.25f * PX);
                pose.scale(.49f, .49f, .49f);
                pose.translate(-.5, 0, -.5);
                CachedBuffers.partial(modeLight(console), state).light(LIT).overlay(overlay).renderInto(pose, solid);
            }
            pose.popPose();
        }
    }

    public static final class MegaTurbine extends SafeBlockEntityRenderer<MegaTurbineBlockEntity> {
        @Override
        public AABB getRenderBoundingBox(MegaTurbineBlockEntity be) {
            return new AABB(be.getBlockPos()).inflate(2);
        }

        @Override
        protected void renderSafe(MegaTurbineBlockEntity be, float partialTick, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            var state = be.getBlockState();
            var front = state.getValue(MegaTurbineBlock.FACING);
            float angle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), front.getAxis());
            var solid = buffers.getBuffer(RenderType.solid());
            shaft(be, front, angle, pose, solid, light, overlay);
            float degrees = (float) Math.toDegrees(angle);
            if (front.getAxisDirection() == Direction.AxisDirection.POSITIVE)
                degrees = -degrees;
            pose.pushPose();
            faceNorthModel(pose, front);
            if (be.isAssembled()) {
                // Static 3×3 octagonal copper/brass shroud + 4 corner gussets inside the 5×5×1 ring.
                CachedBuffers.partial(ModPartialModels.MEGA_TURBINE_SHROUD, state)
                        .light(light).overlay(overlay).renderInto(pose, solid);
                // 3 copies of the 4-blade spoke partial at 0° / 30° / 60° = 12 evenly spaced blades.
                for (int set = 0; set < 3; set++)
                    rotor(state, degrees + set * 30f, pose, solid, light, overlay);
                // Pipe sockets sit on the actual top/bottom center casings (y ± 2).
                for (int end = -2; end <= 2; end += 4) {
                    pose.pushPose();
                    pose.translate(0, end, 0);
                    CachedBuffers.partial(ModPartialModels.MEGA_MANIFOLD, state)
                            .rotateCenteredDegrees(end < 0 ? 180 : 0, Direction.Axis.Z)
                            .light(light).overlay(overlay).renderInto(pose, solid);
                    pose.popPose();
                }
            }
            pose.popPose();
        }

        private static void rotor(BlockState state, float angle, PoseStack pose, VertexConsumer solid,
                int light, int overlay) {
            CachedBuffers.partial(ModPartialModels.MEGA_TURBINE_ROTOR, state)
                    .rotateCenteredDegrees(angle, Direction.Axis.Z)
                    .light(light).overlay(overlay).renderInto(pose, solid);
        }
    }

    public static final class MegaShaft extends SafeBlockEntityRenderer<MegaTurbineShaftBlockEntity> {
        @Override
        protected void renderSafe(MegaTurbineShaftBlockEntity be, float partialTick, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            BlockState state = be.getBlockState();
            Direction.Axis axis = state.getValue(MegaTurbineShaftBlock.AXIS);
            float angle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), axis);
            var buf = CachedBuffers.partial(ModPartialModels.MEGA_TURBINE_SHAFT, state);
            KineticBlockEntityRenderer.kineticRotationTransform(buf, be, axis, angle, light);
            if (axis == Direction.Axis.X)
                buf.rotateCenteredDegrees(90, Direction.Axis.Y);
            else if (axis == Direction.Axis.Y)
                buf.rotateCenteredDegrees(90, Direction.Axis.X);
            buf.overlay(overlay).renderInto(pose, buffers.getBuffer(RenderType.solid()));
        }
    }
}
