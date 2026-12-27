package com.zet.modernindustry.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/**
 * Data generation entry point (wired on the mod bus from {@link com.zet.modernindustry.ModernIndustry}).
 * Run with {@code ./gradlew runData}; output goes to {@code src/generated/resources}.
 */
public final class ModernIndustryDataGen {

    private ModernIndustryDataGen() {
    }

    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        ExistingFileHelper existing = event.getExistingFileHelper();
        CompletableFuture<HolderLookup.Provider> lookup = event.getLookupProvider();

        if (event.includeClient()) {
            generator.addProvider(true, new ModBlockStateProvider(output, existing));
            generator.addProvider(true, new ModLanguageProvider(output));
        }
        if (event.includeServer()) {
            generator.addProvider(true, new ModWorldgenProvider(output, lookup));
            ModBlockTagsProvider blockTags = new ModBlockTagsProvider(output, lookup, existing);
            generator.addProvider(true, blockTags);
            generator.addProvider(true, new ModItemTagsProvider(output, lookup, blockTags.contentsGetter(), existing));
            generator.addProvider(true, new ModFluidTagsProvider(output, lookup, existing));
            generator.addProvider(true, new ModLootTableProvider(output, lookup));
            generator.addProvider(true, new ModRecipeProvider(output, lookup));
            generator.addProvider(true, new net.neoforged.neoforge.common.data.AdvancementProvider(
                    output, lookup, existing, List.of(new ModAdvancements())));
        }
    }
}
