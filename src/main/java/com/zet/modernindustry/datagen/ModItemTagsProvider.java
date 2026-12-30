package com.zet.modernindustry.datagen;

import java.util.concurrent.CompletableFuture;

import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.ModTags;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/**
 * Item tags: PACER concrete backing and charges, plus common {@code c:gears}.
 */
public class ModItemTagsProvider extends ItemTagsProvider {

    public ModItemTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider,
            CompletableFuture<TagsProvider.TagLookup<Block>> blockTags, ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, blockTags, ModernIndustry.MODID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        tag(ModTags.PACER_CHARGES).add(
                ModItems.STANDARD_PULSE_CHARGE.get(),
                ModItems.HIGH_YIELD_FUSION_CAPSULE.get(),
                ModItems.CATALYTIC_FUSION_CAPSULE.get());
        copy(ModTags.PACER_CONCRETE_BACKING, ModTags.PACER_CONCRETE_BACKING_ITEM);

        // Common c: tags: gears
        tag(ModTags.GEARS).add(ModItems.GEAR_BLANK.get());
    }
}
