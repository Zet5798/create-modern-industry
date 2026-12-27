package com.zet.modernindustry.datagen;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.registry.ModWorldgen;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.worldgen.features.FeatureUtils;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class ModWorldgenProvider extends DatapackBuiltinEntriesProvider {
    public ModWorldgenProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
        super(output, lookup, domes(), Set.of(ModernIndustry.MODID));
    }

    private static RegistrySetBuilder domes() {
        var id = ModernIndustry.asResource("rock_salt_dome");
        var configured = ResourceKey.create(Registries.CONFIGURED_FEATURE, id);
        var placed = ResourceKey.create(Registries.PLACED_FEATURE, id);
        return new RegistrySetBuilder()
                .add(Registries.CONFIGURED_FEATURE, c -> FeatureUtils.register(c, configured, ModWorldgen.DOME.get()))
                .add(Registries.PLACED_FEATURE, c -> PlacementUtils.register(c, placed,
                        c.lookup(Registries.CONFIGURED_FEATURE).getOrThrow(configured),
                        RarityFilter.onAverageOnceEvery(56), InSquarePlacement.spread(),
                        HeightRangePlacement.uniform(VerticalAnchor.absolute(-48), VerticalAnchor.absolute(16)),
                        BiomeFilter.biome()))
                .add(NeoForgeRegistries.Keys.BIOME_MODIFIERS, c -> c.register(
                        ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, id),
                        new BiomeModifiers.AddFeaturesBiomeModifier(
                                c.lookup(Registries.BIOME).getOrThrow(BiomeTags.IS_OVERWORLD),
                                HolderSet.direct(c.lookup(Registries.PLACED_FEATURE).getOrThrow(placed)),
                                GenerationStep.Decoration.UNDERGROUND_ORES)));
    }
}
