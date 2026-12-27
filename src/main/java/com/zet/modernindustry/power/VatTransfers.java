package com.zet.modernindustry.power;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.fluids.FluidStack;

/** Deliver a removed controller's contents without force-loading its last surviving member. */
public final class VatTransfers extends SavedData {
    public record Contents(BlockPos previous, FluidStack input, FluidStack output) {}

    private static final Factory<VatTransfers> FACTORY = new Factory<>(VatTransfers::new, VatTransfers::load);
    private final Map<BlockPos, Contents> pending = new HashMap<>();

    public static VatTransfers in(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "modernindustry_vat_transfers");
    }

    public void defer(BlockPos previous, BlockPos recipient, FluidStack input, FluidStack output) {
        pending.put(recipient.immutable(), new Contents(previous.immutable(), input.copy(), output.copy()));
        setDirty();
    }

    public Contents claim(BlockPos previous, BlockPos recipient) {
        Contents contents = pending.get(recipient);
        if (contents == null || !contents.previous.equals(previous))
            return null;
        pending.remove(recipient);
        setDirty();
        return contents;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag entries = new ListTag();
        pending.forEach((recipient, contents) -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("Recipient", recipient.asLong());
            entry.putLong("Previous", contents.previous.asLong());
            if (!contents.input.isEmpty())
                entry.put("Input", contents.input.save(registries));
            if (!contents.output.isEmpty())
                entry.put("Output", contents.output.save(registries));
            entries.add(entry);
        });
        tag.put("Pending", entries);
        return tag;
    }

    public static VatTransfers load(CompoundTag tag, HolderLookup.Provider registries) {
        VatTransfers result = new VatTransfers();
        ListTag entries = tag.getList("Pending", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompound(i);
            result.pending.put(BlockPos.of(entry.getLong("Recipient")),
                    new Contents(BlockPos.of(entry.getLong("Previous")),
                            FluidStack.parseOptional(registries, entry.getCompound("Input")),
                            FluidStack.parseOptional(registries, entry.getCompound("Output"))));
        }
        return result;
    }
}
