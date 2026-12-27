package com.zet.modernindustry.compat.jei;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import com.zet.modernindustry.client.render.PrecisionAssemblerRenderer;
import com.zet.modernindustry.machine.precisionassembler.AssemblerMotion;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Reusable Create-styled 3D animated JEI preview widget rendering a machine
 * block, its two rotating shaft stubs and its active partial model.
 */
public class AnimatedMachineDrawable extends AnimatedKinetics {

    public enum AnimationStyle {
        PRESS,
        ELECTROLYZER,
        ELECTROREFINING,
        CENTRIFUGE,
        ASSEMBLER
    }

    private final BlockState machineState;
    private final PartialModel partModel;
    private final PartialModel secondaryModel;
    private final AnimationStyle style;
    private final PrecisionAssemblerRenderer assembler;
    private AssemblerMotion.Workpiece workpiece;

    void setWorkpiece(AssemblerMotion.Workpiece workpiece) {
        this.workpiece = workpiece;
    }

    public AnimatedMachineDrawable(Block block, PartialModel partModel, PartialModel secondaryModel,
            AnimationStyle style) {
        this.machineState = block.defaultBlockState();
        this.partModel = partModel;
        this.secondaryModel = secondaryModel;
        this.style = style;
        this.assembler = style == AnimationStyle.ASSEMBLER ? new PrecisionAssemblerRenderer() : null;
    }

    @Override
    public void draw(GuiGraphics graphics, int xOffset, int yOffset) {
        PoseStack matrixStack = graphics.pose();
        matrixStack.pushPose();
        matrixStack.translate(xOffset, yOffset, 200);
        matrixStack.mulPose(Axis.XP.rotationDegrees(-18.5f));
        matrixStack.mulPose(Axis.YP.rotationDegrees(assembler == null ? 22.5f : 202.5f));
        int scale = 23;
        if (assembler != null)
            matrixStack.translate(-scale * .5f, 0, -scale * .5f);

        // Draw rotating shaft stubs on both X ends.
        float angle = getCurrentAngle();
        blockElement(shaft(Direction.Axis.X))
                .rotateBlock(angle, 0, 0)
                .scale(scale)
                .render(graphics);

        // Draw machine chassis.
        blockElement(machineState)
                .scale(scale)
                .render(graphics);

        if (assembler != null && workpiece != null) {
            // The GUI block builder flips the Y axis. Apply the same transform
            // to the world renderer so jaws and items follow the exact path.
            matrixStack.scale(scale, -scale, scale);
            assembler.renderMechanism(workpiece, machineState, angle / 360f, matrixStack,
                    graphics.bufferSource(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            graphics.flush();
            matrixStack.popPose();
            return;
        }

        float t = ((System.currentTimeMillis() % 2400L) / 2400.0f);
        float wave = Mth.sin(t * Mth.TWO_PI);

        if (secondaryModel != null) {
            blockElement(secondaryModel)
                    .scale(scale)
                    .render(graphics);
        }

        if (partModel != null) {
            var builder = blockElement(partModel).scale(scale);
            switch (style) {
                case PRESS -> {
                    float punch = t < 0.7f ? (t / 0.7f) : (1.0f - (t - 0.7f) / 0.3f);
                    builder.atLocal(0, -punch * 0.21, 0);
                }
                case ELECTROLYZER -> builder.atLocal(0, ((t * 2.0f) % 1.0f) * 0.22, 0);
                case ELECTROREFINING -> builder.atLocal(0, -0.04 + wave * 0.025, 0);
                case CENTRIFUGE -> builder.rotateBlock(0, angle * 1.5, 0);
            }
            builder.render(graphics);
        }

        matrixStack.popPose();
    }

    @Override
    public int getWidth() {
        return 44;
    }

    @Override
    public int getHeight() {
        return 44;
    }
}
