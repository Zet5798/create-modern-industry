package com.zet.modernindustry.client;

import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.pacer.PacerShockwavePayload;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * Client-local shockwave v2 handler: double-wave flash, delayed deep rumble,
 * ceiling dust motes, and radius-scaled camera shake respecting accessibility toggles.
 */
@EventBusSubscriber(modid = ModernIndustry.MODID, value = Dist.CLIENT)
public final class PacerShockwave {
    private static long began;
    private static float strength;
    private static float pulseIntensity = 1.0f;
    private static boolean rumblePlayed;
    private static BlockPos rumblePos;

    @EventBusSubscriber(modid = ModernIndustry.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Setup {
        @SubscribeEvent
        public static void setup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> PacerShockwavePayload.onPulse(PacerShockwave::start));
        }
    }

    private static void start(BlockPos pos, float intensity, int radius) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null) return;
        Vec3 center = Vec3.atCenterOf(pos);
        float range = Math.max(16f, radius);
        pulseIntensity = Math.clamp(intensity, 0.5f, 2.0f);
        strength = Math.clamp((float) (1 - client.player.position().distanceTo(center) / range), 0, 1);
        began = System.nanoTime();
        rumblePlayed = false;
        rumblePos = pos;
        if (!ModConfig.pacerFlashes()) return;
        int sparks = Math.round(32 * pulseIntensity);
        for (int i = 0; i < sparks; i++) {
            double angle = Math.PI * 2.0 * i / sparks;
            double x = Math.cos(angle), z = Math.sin(angle);
            client.level.addParticle(ParticleTypes.ELECTRIC_SPARK,
                    center.x + x, center.y, center.z + z, x * .45, 0, z * .45);
        }
        // Subtle ceiling dust motes above the player for underground physicality.
        Vec3 p = client.player.position();
        for (int i = 0; i < Math.round(10 * pulseIntensity); i++) {
            double ox = (client.level.random.nextDouble() - 0.5) * 6.0;
            double oz = (client.level.random.nextDouble() - 0.5) * 6.0;
            client.level.addParticle(ParticleTypes.WHITE_SMOKE, p.x + ox, p.y + 3.0, p.z + oz, 0, -0.05, 0);
        }
    }

    @SubscribeEvent
    public static void shake(ViewportEvent.ComputeCameraAngles event) {
        if (strength == 0) return;
        double t = (System.nanoTime() - began) / 650_000_000.0;
        if (!rumblePlayed && t >= 0.35 && rumblePos != null) {
            rumblePlayed = true;
            Minecraft client = Minecraft.getInstance();
            if (client.level != null && client.player != null) {
                float vol = Math.min(2.0f, strength * pulseIntensity * ModConfig.SOUND_VOLUME.get().floatValue());
                if (vol > 0f) {
                    client.level.playLocalSound(rumblePos.getX() + 0.5, rumblePos.getY() + 0.5, rumblePos.getZ() + 0.5,
                            SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, vol, 0.35f, false);
                }
            }
        }
        if (t >= 1) {
            strength = 0;
            rumblePos = null;
            return;
        }
        if (!ModConfig.pacerShake()) return;
        float gain = (float) (strength * pulseIntensity * (1 - t) * (1 - t));
        event.setPitch(event.getPitch() + gain * (float) Math.sin(24 * t));
        event.setRoll(event.getRoll() + .65f * gain * (float) Math.sin(29 * t));
    }

    @SubscribeEvent
    public static void flash(RenderGuiEvent.Post event) {
        if (strength == 0 || !ModConfig.pacerFlashes()) return;
        float t = (System.nanoTime() - began) / 380_000_000f;
        if (t >= 1) return;
        // Double-wave compression flash: primary spike at t=0..0.35, secondary rebound at t=0.45..0.9.
        float wave1 = t < 0.35f ? 1f - (t / 0.35f) : 0f;
        float wave2 = (t >= 0.45f && t < 0.9f) ? 0.45f * (1f - Math.abs((t - 0.675f) / 0.225f)) : 0f;
        int alpha = Math.clamp(Math.round(54 * Math.min(1.5f, pulseIntensity) * strength * Math.max(wave1, wave2)), 0, 120);
        if (alpha <= 0) return;
        var graphics = event.getGuiGraphics();
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), (alpha << 24) | 0xffd18c);
    }
}
