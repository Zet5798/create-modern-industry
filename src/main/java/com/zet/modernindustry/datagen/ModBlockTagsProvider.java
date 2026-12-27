package com.zet.modernindustry.datagen;

import com.zet.modernindustry.registry.PacerBlocks;
import java.util.concurrent.CompletableFuture;

import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModTags;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/** Mining + shape tags for all Modern Industry blocks. */
public class ModBlockTagsProvider extends BlockTagsProvider {

    public ModBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider,
            ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, ModernIndustry.MODID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        var pickaxe = tag(BlockTags.MINEABLE_WITH_PICKAXE);
        PacerBlocks.allBlocks().forEach(b -> pickaxe.add(b));
        tag(ModTags.PACER_CAVITY_SHELL).add(PacerBlocks.CAVITY_LINER.get(), PacerBlocks.ARMORED_VIEWPORT.get(),
                PacerBlocks.DROP_BREECH.get(), PacerBlocks.SPRAY_NOZZLE.get(), PacerBlocks.SUMP_DRAIN.get(),
                PacerBlocks.PACER_CONSOLE.get());
        tag(ModTags.PACER_SALT_BACKING).add(PacerBlocks.ROCK_SALT.get());
        tag(ModTags.PACER_CONCRETE_BACKING).add(
                Blocks.WHITE_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.MAGENTA_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE,
                Blocks.YELLOW_CONCRETE, Blocks.LIME_CONCRETE, Blocks.PINK_CONCRETE, Blocks.GRAY_CONCRETE,
                Blocks.LIGHT_GRAY_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.PURPLE_CONCRETE, Blocks.BLUE_CONCRETE,
                Blocks.BROWN_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.RED_CONCRETE, Blocks.BLACK_CONCRETE);
        for (Block block : new Block[] {
                ModBlocks.HYDRAULIC_PRESS.get(),
                ModBlocks.ELECTROLYZER.get(),
                ModBlocks.ELECTROREFINING_CELL.get(),
                ModBlocks.CENTRIFUGE.get(),
                ModBlocks.PRECISION_ASSEMBLER.get(),
                ModBlocks.REACTION_VAT.get(),
                ModBlocks.FUEL_BURNER.get(),
                ModBlocks.INDUSTRIAL_TURBINE.get(),
                ModBlocks.FUEL_ENGINE.get(),
                ModBlocks.ENGINE_CYLINDER.get()
        }) {
            pickaxe.add(block);
        }

        // Public modpack Reaction Vat heat & cooling tags
        tag(ModTags.VAT_HEAT_PASSIVE).add(
                Blocks.MAGMA_BLOCK, Blocks.FIRE, Blocks.SOUL_FIRE,
                Blocks.LAVA, Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE);
        tag(ModTags.VAT_HEAT_KINDLED);
        tag(ModTags.VAT_HEAT_SEETHING);
        tag(ModTags.VAT_COOLANTS_CHILLED).add(
                Blocks.SNOW_BLOCK, Blocks.SNOW, Blocks.POWDER_SNOW, Blocks.ICE);
        tag(ModTags.VAT_COOLANTS_FROST).add(
                Blocks.PACKED_ICE, Blocks.BLUE_ICE);
    }
}
