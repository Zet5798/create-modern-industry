package com.zet.modernindustry.registry;

import com.zet.modernindustry.ModernIndustry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.Tags;

/**
 * Common {@code c:} item tags plus Modern Industry's progression and public
 * modpack integration tags (blocks, fluids, items).
 */
public final class ModTags {

    private static TagKey<Item> common(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path));
    }

    private static TagKey<Item> mod(String path) {
        return TagKey.create(Registries.ITEM, ModernIndustry.asResource(path));
    }

    private static TagKey<Block> modBlock(String path) {
        return TagKey.create(Registries.BLOCK, ModernIndustry.asResource(path));
    }

    private static TagKey<Fluid> modFluid(String path) {
        return TagKey.create(Registries.FLUID, ModernIndustry.asResource(path));
    }

    public static final TagKey<Item> INGOTS = Tags.Items.INGOTS;
    public static final TagKey<Item> INGOTS_IRON = Tags.Items.INGOTS_IRON;
    public static final TagKey<Item> INGOTS_COPPER = Tags.Items.INGOTS_COPPER;

    public static final TagKey<Item> PLATES = common("plates");
    public static final TagKey<Item> PLATES_IRON = common("plates/iron");
    public static final TagKey<Item> PLATES_COPPER = common("plates/copper");

    public static final TagKey<Item> GEARS = common("gears");

    // Public modpack block tags for Reaction Vat heat and Encased Fan cooling.
    public static final TagKey<Block> VAT_HEAT_PASSIVE = modBlock("vat_heat_passive");
    public static final TagKey<Block> VAT_HEAT_KINDLED = modBlock("vat_heat_kindled");
    public static final TagKey<Block> VAT_HEAT_SEETHING = modBlock("vat_heat_seething");
    public static final TagKey<Block> VAT_COOLANTS_CHILLED = modBlock("vat_coolants_chilled");
    public static final TagKey<Block> VAT_COOLANTS_FROST = modBlock("vat_coolants_frost");

    // Public modpack fluid tags for generators and gas handling.
    public static final TagKey<Fluid> GASES = modFluid("gas");
    public static final TagKey<Fluid> HIGH_PRESSURE_STEAM = modFluid("high_pressure_steam");
    public static final TagKey<Fluid> TURBINE_FUELS = modFluid("turbine_fuels");
    public static final TagKey<Fluid> ENGINE_FUELS = modFluid("engine_fuels");

    public static final TagKey<Block> PACER_CAVITY_SHELL = modBlock("pacer_cavity_shell");
    public static final TagKey<Block> PACER_CONCRETE_BACKING = modBlock("pacer_concrete_backing");
    public static final TagKey<Item> PACER_CONCRETE_BACKING_ITEM = mod("pacer_concrete_backing");
    public static final TagKey<Block> PACER_SALT_BACKING = modBlock("pacer_salt_backing");
    public static final TagKey<Block> PACER_DOME_SHELL = modBlock("pacer_dome_shell");
    public static final TagKey<Block> PACER_DOME_PASS_THROUGH = modBlock("pacer_dome_pass_through");
    public static final TagKey<Item> PACER_CHARGES = mod("pacer_charges");

    private ModTags() {
    }
}
