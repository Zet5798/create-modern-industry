package com.zet.modernindustry.datagen;

import java.util.concurrent.CompletableFuture;

import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModTags;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.FluidTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/**
 * Public fluid tags enabling modpacks and other mods to plug custom fluids
 * straight into the Reaction Vat, Industrial Turbine, and Fuel Engine.
 */
public class ModFluidTagsProvider extends FluidTagsProvider {

    public ModFluidTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider,
            ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, ModernIndustry.MODID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        tag(ModTags.GASES).add(
                ModFluids.VENT_GAS.getSource(),
                ModFluids.HYDROGEN.getSource(),
                ModFluids.OXYGEN.getSource(),
                ModFluids.CHLORINE.getSource(),
                ModFluids.STEAM.getSource(),
                ModFluids.SPENT_STEAM.getSource(),
                ModFluids.PRESSURIZED_STEAM.getSource(),
                ModFluids.SUPERCRITICAL_STEAM.getSource(),
                ModFluids.HELIUM_3.getSource());

        tag(ModTags.HIGH_PRESSURE_STEAM).add(
                ModFluids.PRESSURIZED_STEAM.getSource());

        tag(ModTags.TURBINE_FUELS).add(
                ModFluids.STEAM.getSource(),
                ModFluids.PRESSURIZED_STEAM.getSource());

        tag(ModTags.ENGINE_FUELS).add(
                ModFluids.SYNTHETIC_FUEL.getSource(),
                ModFluids.HYDROGEN.getSource());
    }
}
