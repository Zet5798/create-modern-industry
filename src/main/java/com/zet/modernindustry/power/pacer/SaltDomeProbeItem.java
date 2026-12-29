package com.zet.modernindustry.power.pacer;

import com.zet.modernindustry.registry.PacerBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Prospects already-loaded chunks for subterranean {@code Rock Salt} domes without forcing
 * chunk generation. Reports bearing, horizontal distance, and approximate Y-level.
 */
public final class SaltDomeProbeItem extends Item {
    private static final int CHUNK_RADIUS = 6;
    private static final int MIN_Y = -48;
    private static final int MAX_Y = 56;
    private static final int COOLDOWN_TICKS = 40;

    public SaltDomeProbeItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel server)) {
            return InteractionResultHolder.success(stack);
        }
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        BlockPos origin = player.blockPosition();
        BlockPos found = findNearestRockSalt(server, origin);
        if (found == null) {
            server.playSound(null, origin, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.7F, 0.7F);
            player.displayClientMessage(Component.translatable("item.modernindustry.salt_dome_probe.none"), true);
        } else {
            int dx = found.getX() - origin.getX();
            int dz = found.getZ() - origin.getZ();
            int dist = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
            String dir = compass(dx, found.getY() - origin.getY(), dz);
            server.playSound(null, origin, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.85F, 1.25F);
            player.displayClientMessage(Component.translatable("item.modernindustry.salt_dome_probe.found",
                    dist, dir, found.getY()), true);
        }
        return InteractionResultHolder.consume(stack);
    }

    public static BlockPos findNearestRockSalt(ServerLevel level, BlockPos origin) {
        int baseChunkX = origin.getX() >> 4;
        int baseChunkZ = origin.getZ() >> 4;
        int minY = Math.max(level.getMinBuildHeight(), MIN_Y);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, MAX_Y);
        var rockSalt = PacerBlocks.ROCK_SALT.get();
        BlockPos best = null;
        double bestDistSq = Double.MAX_VALUE;
        if (minY > maxY) return null;
        for (int cx = baseChunkX - CHUNK_RADIUS; cx <= baseChunkX + CHUNK_RADIUS; cx++) {
            for (int cz = baseChunkZ - CHUNK_RADIUS; cz <= baseChunkZ + CHUNK_RADIUS; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                int x0 = cx << 4, z0 = cz << 4;
                int nx = Math.clamp(origin.getX(), x0, x0 + 15);
                int nz = Math.clamp(origin.getZ(), z0, z0 + 15);
                // Reject whole sections by distance and palette. A sparse sampling grid misses
                // dome edges, and stopping at the first hit gives the roof even from below.
                for (int sy = minY >> 4; sy <= maxY >> 4; sy++) {
                    int bottom = Math.max(minY, sy << 4), top = Math.min(maxY, (sy << 4) + 15);
                    int ny = Math.clamp(origin.getY(), bottom, top);
                    if (origin.distToLowCornerSqr(nx, ny, nz) >= bestDistSq) continue;
                    var section = chunk.getSection(chunk.getSectionIndexFromSectionY(sy));
                    if (!section.maybeHas(state -> state.is(rockSalt))) continue;
                    for (int y = bottom; y <= top; y++) {
                        if (origin.distToLowCornerSqr(nx, y, nz) >= bestDistSq) continue;
                        for (int z = z0; z < z0 + 16; z++) {
                            for (int x = x0; x < x0 + 16; x++) {
                                double d2 = origin.distToLowCornerSqr(x, y, z);
                                if (d2 >= bestDistSq || !section.getBlockState(x & 15, y & 15, z & 15).is(rockSalt))
                                    continue;
                                bestDistSq = d2;
                                best = new BlockPos(x, y, z);
                            }
                        }
                    }
                }
            }
        }
        return best;
    }

    private static String compass(int dx, int dy, int dz) {
        if (dx == 0 && dz == 0) return dy > 0 ? "ABOVE" : "BELOW";
        double angle = Math.toDegrees(Math.atan2(dx, -dz));
        if (angle < 0) angle += 360.0;
        String[] dirs = { "N", "NE", "E", "SE", "S", "SW", "W", "NW" };
        return dirs[(int) Math.round(angle / 45.0) % 8];
    }
}
