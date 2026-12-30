package com.zet.modernindustry.power.pacer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Dimension-local work left by consoles dismantled across an unloaded chunk boundary. */
public final class PacerPanelCleanup extends SavedData {
    private static final String KEY = "modernindustry_pacer_panels";
    private static final Factory<PacerPanelCleanup> FACTORY = new Factory<>(PacerPanelCleanup::new, PacerPanelCleanup::load);
    private final Map<Long, Set<BlockPos>> pending = new HashMap<>();
    private final LinkedHashSet<Long> ready = new LinkedHashSet<>();

    static void register() {
        NeoForge.EVENT_BUS.addListener(PacerPanelCleanup::onLoad);
        NeoForge.EVENT_BUS.addListener(PacerPanelCleanup::onUnload);
        NeoForge.EVENT_BUS.addListener(PacerPanelCleanup::afterTick);
    }

    static PacerPanelCleanup writable(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, KEY);
    }

    static PacerPanelCleanup existing(ServerLevel level) {
        return level.getDataStorage().get(FACTORY, KEY);
    }

    private static void onLoad(ChunkEvent.Load event) {
        // This fires before the chunk is FULL. Record its key, never query its blocks here.
        if (event.getLevel() instanceof ServerLevel level) {
            var queue = existing(level);
            if (queue != null) queue.chunkLoaded(event.getChunk().getPos());
        }
    }

    private static void onUnload(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            var queue = existing(level);
            if (queue != null) queue.ready.remove(event.getChunk().getPos().toLong());
        }
    }

    private static void afterTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            var queue = existing(level);
            if (queue != null) queue.process(level);
        }
    }

    public void defer(BlockPos panel) {
        if (pending.computeIfAbsent(ChunkPos.asLong(panel), key -> new HashSet<>()).add(panel.immutable()))
            setDirty();
    }

    public void chunkLoaded(ChunkPos chunk) {
        if (pending.containsKey(chunk.toLong())) ready.add(chunk.toLong());
    }

    /** A new valid console owns these faces, even if an old unlock is still queued. */
    void claimShaft(BlockPos head, BlockPos throat) {
        long key = ChunkPos.asLong(head);
        var panels = pending.get(key);
        if (panels == null) return;
        if (panels.removeIf(p -> p.getX() == head.getX() && p.getZ() == head.getZ()
                && p.getY() <= head.getY() && p.getY() >= throat.getY())) setDirty();
        if (panels.isEmpty()) {
            pending.remove(key);
            ready.remove(key);
        }
    }

    public void claim(CavityValidator.Bounds shell) {
        if (pending.isEmpty() || !shell.supported()) return;
        for (int x = shell.min().getX() >> 4; x <= shell.max().getX() >> 4; x++) {
            for (int z = shell.min().getZ() >> 4; z <= shell.max().getZ() >> 4; z++) {
                long key = ChunkPos.asLong(x, z);
                Set<BlockPos> panels = pending.get(key);
                if (panels == null) continue;
                if (panels.removeIf(p -> shell.contains(p) && shell.faces(p) > 0)) setDirty();
                if (panels.isEmpty()) {
                    pending.remove(key);
                    ready.remove(key);
                }
            }
        }
    }

    /** Process at most one loaded chunk and 256 positions per tick. No scan of sleeping chunks. */
    public void process(ServerLevel level) {
        if (ready.isEmpty()) return;
        long key = ready.removeFirst();
        if (level.getChunkSource().getChunkNow(ChunkPos.getX(key), ChunkPos.getZ(key)) == null) {
            ready.add(key);
            return;
        }
        Set<BlockPos> panels = pending.get(key);
        var iterator = panels.iterator();
        for (int budget = 256; budget > 0 && iterator.hasNext(); budget--) {
            BlockPos p = iterator.next();
            iterator.remove();
            var state = level.getBlockState(p);
            var next = state;
            if (next.hasProperty(PacerPartBlock.ASSEMBLED) && next.getValue(PacerPartBlock.ASSEMBLED))
                next = next.setValue(PacerPartBlock.ASSEMBLED, false);
            if (next.hasProperty(ArmoredViewportBlock.HEAT_LEVEL) && next.getValue(ArmoredViewportBlock.HEAT_LEVEL) != 0)
                next = next.setValue(ArmoredViewportBlock.HEAT_LEVEL, 0);
            if (next != state)
                level.setBlock(p, next, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        if (panels.isEmpty()) pending.remove(key);
        else ready.add(key);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        tag.putLongArray("Panels", pending.values().stream().flatMap(Set::stream).mapToLong(BlockPos::asLong).toArray());
        return tag;
    }

    public static PacerPanelCleanup load(CompoundTag tag, HolderLookup.Provider reg) {
        var queue = new PacerPanelCleanup();
        for (long panel : tag.getLongArray("Panels")) queue.defer(BlockPos.of(panel));
        queue.setDirty(false);
        return queue;
    }
}
