package com.zet.modernindustry.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Shared NeoForge {@link IClientFluidTypeExtensions} fluid box renderer.
 * Avoids Catnip's fluid helper classes that changed between Create 6.0.4 and 6.0.10.
 */
public final class FluidBoxRenderer {

    private FluidBoxRenderer() {
    }

    public static void renderFluid(FluidStack stack, float x1, float y1, float z1, float x2, float y2, float z2,
            PoseStack ms, MultiBufferSource bufferSource, int light) {
        if (stack.isEmpty() || y2 <= y1 || x2 <= x1 || z2 <= z1)
            return;

        IClientFluidTypeExtensions ext = IClientFluidTypeExtensions.of(stack.getFluid());
        ResourceLocation stillTex = ext.getStillTexture(stack);
        if (stillTex == null)
            return;
        TextureAtlasSprite sprite = Minecraft.getInstance()
                .getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(stillTex);
        int argb = ext.getTintColor(stack);
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        if (a == 0)
            a = 255;

        int fluidLight = Math.max(light & 0xFFFF, stack.getFluidType().getLightLevel(stack) << 4)
                | (light & 0xFFFF0000);

        VertexConsumer vc = bufferSource.getBuffer(RenderType.translucent());
        PoseStack.Pose pose = ms.last();

        float u0 = sprite.getU0(), u1 = sprite.getU1();
        float v0 = sprite.getV0(), v1 = sprite.getV1();
        float du = u1 - u0, dv = v1 - v0;
        float uX0 = u0 + du * x1, uX1 = u0 + du * x2;
        float uZ0 = u0 + du * z1, uZ1 = u0 + du * z2;
        float vY0 = v0 + dv * y1, vY1 = v0 + dv * y2;
        float vZ0 = v0 + dv * z1, vZ1 = v0 + dv * z2;

        quad(vc, pose, r, g, b, a, fluidLight, 0, 1, 0,
                x1, y2, z1, uX0, vZ0, x1, y2, z2, uX0, vZ1, x2, y2, z2, uX1, vZ1, x2, y2, z1, uX1, vZ0);
        quad(vc, pose, r, g, b, a, fluidLight, 0, -1, 0,
                x1, y1, z2, uX0, vZ1, x1, y1, z1, uX0, vZ0, x2, y1, z1, uX1, vZ0, x2, y1, z2, uX1, vZ1);
        quad(vc, pose, r, g, b, a, fluidLight, 0, 0, -1,
                x2, y1, z1, uX1, vY0, x1, y1, z1, uX0, vY0, x1, y2, z1, uX0, vY1, x2, y2, z1, uX1, vY1);
        quad(vc, pose, r, g, b, a, fluidLight, 0, 0, 1,
                x1, y1, z2, uX0, vY0, x2, y1, z2, uX1, vY0, x2, y2, z2, uX1, vY1, x1, y2, z2, uX0, vY1);
        quad(vc, pose, r, g, b, a, fluidLight, -1, 0, 0,
                x1, y1, z1, uZ0, vY0, x1, y1, z2, uZ1, vY0, x1, y2, z2, uZ1, vY1, x1, y2, z1, uZ0, vY1);
        quad(vc, pose, r, g, b, a, fluidLight, 1, 0, 0,
                x2, y1, z2, uZ1, vY0, x2, y1, z1, uZ0, vY0, x2, y2, z1, uZ0, vY1, x2, y2, z2, uZ1, vY1);
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose pose, int r, int g, int b, int a, int light,
            float nx, float ny, float nz,
            float x1, float y1, float z1, float u1, float v1,
            float x2, float y2, float z2, float u2, float v2,
            float x3, float y3, float z3, float u3, float v3,
            float x4, float y4, float z4, float u4, float v4) {
        vertex(vc, pose, x1, y1, z1, r, g, b, a, u1, v1, light, nx, ny, nz);
        vertex(vc, pose, x2, y2, z2, r, g, b, a, u2, v2, light, nx, ny, nz);
        vertex(vc, pose, x3, y3, z3, r, g, b, a, u3, v3, light, nx, ny, nz);
        vertex(vc, pose, x4, y4, z4, r, g, b, a, u4, v4, light, nx, ny, nz);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose,
            float x, float y, float z, int r, int g, int b, int a,
            float u, float v, int light, float nx, float ny, float nz) {
        vc.addVertex(pose, x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
    }
}
