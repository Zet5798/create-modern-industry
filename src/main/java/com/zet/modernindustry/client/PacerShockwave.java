package com.zet.modernindustry.client;

import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.pacer.PacerShockwavePayload;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Client-local accessibility switches are independent of the server's damage policy. */
@EventBusSubscriber(modid = ModernIndustry.MODID, value = Dist.CLIENT)
public final class PacerShockwave {
    private static long began;
    private static float strength;

    @EventBusSubscriber(modid = ModernIndustry.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Setup {
        @SubscribeEvent
        public static void setup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> PacerShockwavePayload.onPulse(PacerShockwave::start));
        }
    }

    private static void start(BlockPos pos) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null) return;
        Vec3 center = Vec3.atCenterOf(pos);
        strength = Math.clamp((float) (1 - client.player.position().distanceTo(center) / 48), 0, 1);
        began = System.nanoTime();
        if (!ModConfig.pacerFlashes()) return;
        for (int i = 0; i < 32; i++) {
            double angle = Math.PI * i / 16;
            double x = Math.cos(angle), z = Math.sin(angle);
            client.level.addParticle(ParticleTypes.ELECTRIC_SPARK, center.x + x, center.y, center.z + z, x * .45, 0, z * .45);
        }
    }

    @SubscribeEvent
    public static void shake(ViewportEvent.ComputeCameraAngles event) {
        if (strength == 0) return;
        double t = (System.nanoTime() - began) / 450_000_000.0;
        if (t >= 1) {
            strength = 0;
            return;
        }
        if (!ModConfig.pacerShake()) return;
        float gain = (float) (strength * (1 - t) * (1 - t));
        event.setPitch(event.getPitch() + gain * (float) Math.sin(22 * t));
        event.setRoll(event.getRoll() + .6f * gain * (float) Math.sin(27 * t));
    }

    @SubscribeEvent
    public static void flash(RenderGuiEvent.Post event) {
        if (strength == 0 || !ModConfig.pacerFlashes()) return;
        float t = (System.nanoTime() - began) / 200_000_000f;
        if (t >= 1) return;
        int alpha = Math.round(54 * strength * (1 - t));
        var graphics = event.getGuiGraphics();
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), (alpha << 24) | 0xffd18c);
    }
}
