package com.zet.modernindustry.client;

import com.simibubi.create.foundation.item.ItemDescription;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.client.ponder.ModernIndustryPonderPlugin;
import com.zet.modernindustry.client.render.CentrifugeRenderer;
import com.zet.modernindustry.client.render.ElectrolyzerRenderer;
import com.zet.modernindustry.client.render.ElectrorefiningCellRenderer;
import com.zet.modernindustry.client.render.FuelEngineRenderer;
import com.zet.modernindustry.client.render.HydraulicPressRenderer;
import com.zet.modernindustry.client.render.IndustrialTurbineRenderer;
import com.zet.modernindustry.client.render.ModPartialModels;
import com.zet.modernindustry.client.render.PacerRenderers;
import com.zet.modernindustry.client.render.PrecisionAssemblerRenderer;
import com.zet.modernindustry.client.render.ReactionVatRenderer;
import com.zet.modernindustry.registry.ModBlockEntities;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.PacerBlockEntities;

import net.createmod.catnip.lang.FontHelper;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Client-only setup: registers our Ponder plugin with Ponder's index (Ponder
 * itself does not discover third-party plugins automatically; Create does the
 * same in its client init), initializes partial models and registers the
 * machine animation renderers. Everything here stays off the dedicated server
 * via {@code Dist.CLIENT}.
 */
@EventBusSubscriber(modid = ModernIndustry.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ModernIndustryClient {

    private ModernIndustryClient() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        ModPartialModels.init();
        PonderIndex.addPlugin(new ModernIndustryPonderPlugin());
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(ModFluids.MOLTEN_SALT.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.MOLTEN_SALT.getSource(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.SUPERHEATED_MOLTEN_SALT.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.SUPERHEATED_MOLTEN_SALT.getSource(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.CAUSTIC_SOLUTION.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.CAUSTIC_SOLUTION.getSource(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.COPPER_SULFATE_SOLUTION.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.COPPER_SULFATE_SOLUTION.getSource(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.VOLATILE_ELECTROLYTE.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.VOLATILE_ELECTROLYTE.getSource(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.SYNTHETIC_FUEL.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.SYNTHETIC_FUEL.getSource(), RenderType.translucent());
        });
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(PacerBlockEntities.PACER_PORT.get(), context -> new PacerRenderers.Port());
        event.registerBlockEntityRenderer(PacerBlockEntities.PACER_CONSOLE.get(), context -> new PacerRenderers.Console());
        event.registerBlockEntityRenderer(PacerBlockEntities.CAVITY_DISSOLVER.get(), context -> new PacerRenderers.CavityDissolver());
        event.registerBlockEntityRenderer(PacerBlockEntities.PRESSURE_RELIEF_VALVE.get(), context -> new PacerRenderers.PressureReliefValve());
        event.registerBlockEntityRenderer(PacerBlockEntities.GAS_SCRUBBER.get(), context -> new PacerRenderers.GasScrubber());
        event.registerBlockEntityRenderer(PacerBlockEntities.MEGA_TURBINE.get(), context -> new PacerRenderers.MegaTurbine());
        event.registerBlockEntityRenderer(PacerBlockEntities.MEGA_TURBINE_SHAFT.get(), context -> new PacerRenderers.MegaShaft());
        event.registerBlockEntityRenderer(ModBlockEntities.HYDRAULIC_PRESS.get(),
                context -> new HydraulicPressRenderer());
        event.registerBlockEntityRenderer(ModBlockEntities.ELECTROLYZER.get(),
                context -> new ElectrolyzerRenderer());
        event.registerBlockEntityRenderer(ModBlockEntities.ELECTROREFINING_CELL.get(),
                context -> new ElectrorefiningCellRenderer());
        event.registerBlockEntityRenderer(ModBlockEntities.CENTRIFUGE.get(),
                context -> new CentrifugeRenderer());
        event.registerBlockEntityRenderer(ModBlockEntities.PRECISION_ASSEMBLER.get(),
                context -> new PrecisionAssemblerRenderer());
        event.registerBlockEntityRenderer(ModBlockEntities.REACTION_VAT.get(),
                context -> new ReactionVatRenderer());
        event.registerBlockEntityRenderer(ModBlockEntities.INDUSTRIAL_TURBINE.get(),
                context -> new IndustrialTurbineRenderer());
        event.registerBlockEntityRenderer(ModBlockEntities.FUEL_ENGINE.get(),
                context -> new FuelEngineRenderer());
    }

    @EventBusSubscriber(modid = ModernIndustry.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
    public static final class GameEvents {
        private static final String MANUAL_KEY = "item.modernindustry.pacer_manual";

        private GameEvents() {}

        @SubscribeEvent
        public static void onItemTooltip(ItemTooltipEvent event) {
            var stack = event.getItemStack();
            if (!stack.is(Items.WRITTEN_BOOK)) return;
            var name = stack.get(DataComponents.ITEM_NAME);
            if (name == null || !(name.getContents() instanceof TranslatableContents tc)
                    || !MANUAL_KEY.equals(tc.getKey())) return;
            var desc = ItemDescription.create(MANUAL_KEY + ".tooltip", FontHelper.Palette.STANDARD_CREATE);
            if (desc != null) event.getToolTip().addAll(1, desc.getCurrentLines());
        }
    }
}
