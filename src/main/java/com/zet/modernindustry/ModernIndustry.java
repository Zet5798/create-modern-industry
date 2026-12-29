package com.zet.modernindustry;

import com.zet.modernindustry.registry.PacerBlocks;
import com.zet.modernindustry.registry.PacerBlockEntities;
import com.zet.modernindustry.registry.ModWorldgen;
import com.zet.modernindustry.registry.PacerRecipeCondition;
import com.zet.modernindustry.power.pacer.PacerChamber;
import com.zet.modernindustry.power.pacer.PacerPower;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;
import net.createmod.catnip.lang.FontHelper;
import com.zet.modernindustry.machine.centrifuge.CentrifugeBlockEntity;
import com.zet.modernindustry.machine.electrolyzer.ElectrolyzerBlockEntity;
import com.zet.modernindustry.machine.electrorefining.ElectrorefiningCellBlockEntity;
import com.zet.modernindustry.machine.hydraulicpress.HydraulicPressBlockEntity;
import com.zet.modernindustry.machine.precisionassembler.PrecisionAssemblerBlockEntity;
import com.zet.modernindustry.compat.display.ModDisplaySources;
import com.zet.modernindustry.datagen.ModernIndustryDataGen;
import com.zet.modernindustry.power.FuelBurnerBlockEntity;
import com.zet.modernindustry.power.FuelCanisterItem;
import com.zet.modernindustry.power.FuelEngineBlockEntity;
import com.zet.modernindustry.power.IndustrialTurbineBlockEntity;
import com.zet.modernindustry.power.ReactionVatBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModBlockEntities;
import com.zet.modernindustry.registry.ModCreativeTabs;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.ModRecipeTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig.Type;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(ModernIndustry.MODID)
public class ModernIndustry {

    public static final String MODID = "modernindustry";
    public static final String NAME = "Create: Modern Industry";
    public static final Logger LOGGER = LoggerFactory.getLogger(NAME);

    /**
     * Single registrate instance for the whole mod. Tabs are registered
     * manually (ModCreativeTabs), so the auto-tab is disabled — same pattern
     * as Create: Copycats+ Arches.
     */
    public static final CreateRegistrate REGISTRATE = new com.zet.modernindustry.registry.ModernIndustryRegistrate(MODID)
            .defaultCreativeTab((ResourceKey<CreativeModeTab>) null)
            .setTooltipModifierFactory(item ->
                    new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE)
                            .andThen(TooltipModifier.mapNull(KineticStats.create(item))));

    public ModernIndustry(IEventBus modBus, ModContainer container) {
        REGISTRATE.registerEventListeners(modBus);

        container.registerConfig(Type.COMMON, ModConfig.SPEC);

        ModCreativeTabs.register(modBus);
        ModItems.register();
        ModFluids.register();
        ModBlocks.register();
        ModBlockEntities.register();
        PacerBlocks.register();
        PacerBlockEntities.register();
        PacerChamber.register(modBus);
        PacerPower.register(modBus);
        ModWorldgen.register(modBus);
        PacerRecipeCondition.register(modBus);
        ModDisplaySources.register();
        ModRecipeTypes.register(modBus);
        modBus.addListener(ModernIndustryDataGen::gatherData);
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            ModDisplaySources.bindBlocks();
            FuelBurnerBlockEntity.registerBoilerHeater();
        }));

        // Overhead actor, fluid bucket, and power system capabilities.
        modBus.addListener(HydraulicPressBlockEntity::registerCapabilities);
        modBus.addListener(ElectrolyzerBlockEntity::registerCapabilities);
        modBus.addListener(PrecisionAssemblerBlockEntity::registerCapabilities);
        modBus.addListener(ReactionVatBlockEntity::registerCapabilities);
        modBus.addListener(FuelBurnerBlockEntity::registerCapabilities);
        modBus.addListener(IndustrialTurbineBlockEntity::registerCapabilities);
        modBus.addListener(FuelEngineBlockEntity::registerCapabilities);
        modBus.addListener(FuelCanisterItem::registerCapabilities);
        modBus.addListener(ModFluids::registerBucketCapabilities);

        LOGGER.info("Initialized {} — may your shafts never stall.", NAME);
    }

    /** {@code modernindustry:<path>} */
    public static ResourceLocation asResource(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}