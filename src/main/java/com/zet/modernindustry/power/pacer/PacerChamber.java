package com.zet.modernindustry.power.pacer;

import java.util.List;
import java.util.Optional;

import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.power.pacer.CavityValidator.Bounds;
import com.zet.modernindustry.registry.PacerBlockEntities;
import com.zet.modernindustry.registry.PacerBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class PacerChamber {
    static final float STANDARD_BREECH_POWER = 6.0F;
    static final float HIGH_YIELD_BREECH_POWER = 12.0F;

    private PacerChamber() {}

    public static void register(IEventBus bus) {
        PacerPanelCleanup.register();
        bus.addListener(PacerChamber::capabilities);
        bus.addListener(PacerShockwavePayload::register);
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, PacerBlockEntities.PACER_CONSOLE.get(),
                (be, side) -> side == Direction.DOWN ? be.recovery() : null);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, PacerBlockEntities.PACER_PORT.get(),
                (be, side) -> be.itemSide(side) ? be : null);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, PacerBlockEntities.PACER_PORT.get(),
                (be, side) -> be.fluidSide(side) ? be : null);
    }

    static void clang(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS,
                ModConfig.SOUND_VOLUME.get().floatValue(), 0.6F);
    }

    static void spray(ServerLevel level, List<BlockPos> nozzles, BlockPos start, Bounds bounds, int remaining,
            float progress, boolean dry) {
        if (progress >= 0) {
            double y = start.getY() + 0.5 - progress * progress * (start.getY() - bounds.center().getY());
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, start.getX() + 0.5, y, start.getZ() + 0.5,
                    2, 0.08, 0.15, 0.08, 0.03);
        }
        if (dry || remaining % 2 != 0) return;
        // Limit packet rate even on a full ring of nozzles.
        for (int i = 0; i < Math.min(nozzles.size(), 8); i++) {
            BlockPos p = nozzles.get((i + remaining * 4) % nozzles.size());
            Vec3 jet = Vec3.atCenterOf(p.relative(level.getBlockState(p).getValue(PacerNozzleBlock.FACING)));
            level.sendParticles(ParticleTypes.FALLING_LAVA, jet.x, jet.y, jet.z, 7, .28, .12, .28, .04);
        }
    }

    static void pulse(ServerLevel level, BlockPos pos) {
        pulse(level, pos, 48, 1.0f);
    }

    static void pulse(ServerLevel level, BlockPos pos, int radius, float intensity) {
        float volume = ModConfig.SOUND_VOLUME.get().floatValue();
        level.playSound(null, pos, SoundEvents.DRAGON_FIREBALL_EXPLODE, SoundSource.BLOCKS,
                4 * intensity * volume, Math.max(0.35F, 0.58F - (intensity - 1.0F) * 0.1F));
        level.playSound(null, pos, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 2 * volume, .5F);
        Vec3 center = Vec3.atCenterOf(pos);
        level.sendParticles(ParticleTypes.WHITE_SMOKE, center.x, center.y, center.z,
                Math.round(35 * intensity), .3, .3, .3, .18);
        PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, radius,
                new PacerShockwavePayload(pos, intensity, radius));
    }

    // A pressure burst is deliberately limited to the vent and nearby dome glazing.
    // Use the ordinary TNT interaction so server protection events can cancel it.
    static void reliefBurst(ServerLevel level, BlockPos valve, java.util.Set<BlockPos> wall) {
        if (!ModConfig.pacerDestructiveFailures()) {
            pulse(level, valve);
            return;
        }
        level.explode(null, null, new ExplosionDamageCalculator() {
            @Override
            public Optional<Float> getBlockExplosionResistance(Explosion e, BlockGetter w, BlockPos p,
                    BlockState state, FluidState fluid) {
                return Optional.of(state.isAir() || shouldBlockExplode(e, w, p, state, 0) ? 0F : 1200F);
            }

            @Override
            public boolean shouldBlockExplode(Explosion e, BlockGetter w, BlockPos p, BlockState s, float strength) {
                return p.equals(valve) || wall.contains(p) && (s.is(net.minecraft.world.level.block.Blocks.GLASS)
                        || s.is(net.minecraft.world.level.block.Blocks.TINTED_GLASS)
                        || s.is(PacerBlocks.ARMORED_VIEWPORT.get()));
            }
        }, Vec3.atCenterOf(valve), 2.5F, false, Level.ExplosionInteraction.TNT);
    }

    static void rupture(ServerLevel level, Bounds bounds, String cause) {
        boolean valve = cause.equals("valve");
        float power = (float) (valve ? ModConfig.pacerValveFailureExplosionPower()
                : cause.equals("dry") ? ModConfig.pacerDryFireExplosionPower() : ModConfig.pacerBreachExplosionPower());
        if (!ModConfig.pacerDestructiveFailures() || power <= 0) {
            pulse(level, bounds.center());
            return;
        }
        // Concentrate the rupture at the inside face, even in a 15-wide cavity. Ordinary external
        // explosions still see 1200 resistance. Use TNT interaction so protection events can cancel
        // or trim the affected list. Never destroy arbitrary neighboring blocks by hand.
        BlockPos target = valve ? bounds.sump() : bounds.center().south(bounds.depth() / 2);
        Vec3 origin = Vec3.atCenterOf(valve ? target.above() : target.north());
        level.explode(null, null, new ExplosionDamageCalculator() {
            private boolean vulnerable(BlockPos p, BlockState s) {
                if (valve) return p.equals(target) && s.is(PacerBlocks.SUMP_DRAIN.get());
                return p.getZ() == target.getZ() && p.distSqr(target) <= 2
                        && (s.getBlock() instanceof PacerPartBlock || s.is(PacerBlocks.ROCK_SALT.get()));
            }

            @Override
            public Optional<Float> getBlockExplosionResistance(Explosion explosion, BlockGetter world, BlockPos p,
                    BlockState state, FluidState fluid) {
                if (vulnerable(p, state)) return Optional.of(0F);
                if (p.getX() < bounds.min().getX() || p.getY() < bounds.min().getY()
                        || p.getZ() < bounds.min().getZ() || p.getX() > bounds.max().getX()
                        || p.getY() > bounds.max().getY() || p.getZ() > bounds.max().getZ())
                    return Optional.of(1200F);
                return super.getBlockExplosionResistance(explosion, world, p, state, fluid);
            }

            @Override
            public boolean shouldBlockExplode(Explosion explosion, BlockGetter world, BlockPos pos, BlockState state,
                    float strength) {
                return vulnerable(pos, state);
            }
        }, origin, power, false, Level.ExplosionInteraction.TNT);
    }

    static boolean isPacerDestructible(BlockState state) {
        var block = state.getBlock();
        return block instanceof PacerPartBlock
                || block instanceof PacerPortBlock
                || block instanceof PacerNozzleBlock
                || block instanceof PacerConsoleBlock
                || block instanceof HeatExchangerBlock
                || block instanceof GasScrubberBlock
                || state.is(PacerBlocks.ROCK_SALT.get());
    }

    static BlockPos findImpact(ServerLevel level, BlockPos breechPos) {
        int minY = level.getMinBuildHeight();
        int lowestY = Math.max(minY, breechPos.getY() - 64);
        BlockPos lastAir = breechPos.below();
        for (int y = breechPos.getY() - 1; y >= lowestY; y--) {
            BlockPos probe = new BlockPos(breechPos.getX(), y, breechPos.getZ());
            if (!level.isLoaded(probe)) break;
            if (!level.getBlockState(probe).getCollisionShape(level, probe).isEmpty()) return probe;
            lastAir = probe;
        }
        return lastAir;
    }

    static void blast(ServerLevel level, BlockPos breechPos, BlockPos impactPos, boolean highYield) {
        float power = highYield ? HIGH_YIELD_BREECH_POWER : STANDARD_BREECH_POWER;
        if (!ModConfig.pacerDestructiveFailures()) {
            pulse(level, impactPos);
            return;
        }
        // Lower PACER shell/port resistance (normally 1200F) to steel-level 6F so an
        // uncontained or improperly set-up drop breaks nearby walls and ports while leaving
        // obsidian and bedrock untouched. Uses TNT interaction for protection events.
        // Place the blast just above the impacted surface so rays aren't attenuated inside it.
        Vec3 origin = new Vec3(impactPos.getX() + 0.5, impactPos.getY() + 1.05, impactPos.getZ() + 0.5);
        level.explode(null, null, new ExplosionDamageCalculator() {
            @Override
            public Optional<Float> getBlockExplosionResistance(Explosion explosion, BlockGetter world, BlockPos p,
                    BlockState state, FluidState fluid) {
                if (isPacerDestructible(state)) return Optional.of(6.0F);
                return super.getBlockExplosionResistance(explosion, world, p, state, fluid);
            }
        }, origin, power, false, Level.ExplosionInteraction.TNT);
    }
}
