package com.zet.modernindustry.registry;

import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.pacer.PacerManual;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {

    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ModernIndustry.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB = TABS.register("main", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + ModernIndustry.MODID))
                    .icon(() -> new ItemStack(ModItems.INDUSTRY_CORE.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.INDUSTRY_CORE.get());
                        output.accept(ModItems.INCOMPLETE_INDUSTRY_CORE.get());
                        output.accept(ModBlocks.HYDRAULIC_PRESS.get());
                        output.accept(ModBlocks.ELECTROLYZER.get());
                        output.accept(ModBlocks.ELECTROREFINING_CELL.get());
                        output.accept(ModBlocks.CENTRIFUGE.get());
                        output.accept(ModBlocks.PRECISION_ASSEMBLER.get());
                        output.accept(ModBlocks.REACTION_VAT.get());
                        output.accept(ModBlocks.FUEL_BURNER.get());
                        output.accept(ModBlocks.INDUSTRIAL_TURBINE.get());
                        output.accept(ModBlocks.FUEL_ENGINE.get());
                        output.accept(ModBlocks.ENGINE_CYLINDER.get());
                        output.accept(ModFluids.HYDROGEN_BUCKET.get());
                        output.accept(ModFluids.OXYGEN_BUCKET.get());
                        output.accept(ModFluids.CHLORINE_BUCKET.get());
                        output.accept(ModFluids.STEAM_BUCKET.get());
                        output.accept(ModFluids.SPENT_STEAM_BUCKET.get());
                        output.accept(ModFluids.CAUSTIC_SOLUTION.get().getBucket());
                        output.accept(ModFluids.COPPER_SULFATE_SOLUTION.get().getBucket());
                        output.accept(ModFluids.VOLATILE_ELECTROLYTE.get().getBucket());
                        output.accept(ModFluids.SYNTHETIC_FUEL.get().getBucket());
                        output.accept(ModItems.FUEL_CANISTER.get());
                        output.accept(ModItems.SALT.get());
                        output.accept(ModItems.GEAR_BLANK.get());
                        output.accept(ModItems.INDUSTRIAL_COMPONENT.get());
                        PacerBlocks.allBlocks().forEach(output::accept);
                        output.accept(PacerManual.createStack());
                        output.accept(ModItems.SALT_DOME_PROBE.get());
                        output.accept(ModItems.STANDARD_PULSE_CHARGE.get());
                        output.accept(ModItems.HIGH_YIELD_FUSION_CAPSULE.get());
                        output.accept(ModItems.CATALYTIC_FUSION_CAPSULE.get());
                        output.accept(ModItems.IRRADIATED_SALT.get());
                        output.accept(ModItems.IRRADIATED_ASH.get());
                        output.accept(ModItems.FUSED_SALT_CRYSTAL.get());
                        output.accept(ModFluids.MOLTEN_SALT.getSource().getBucket());
                        output.accept(ModFluids.SUPERHEATED_MOLTEN_SALT.getSource().getBucket());
                        output.accept(ModFluids.CRITICAL_MOLTEN_SALT.getSource().getBucket());
                        output.accept(ModFluids.HEAVY_WATER.getSource().getBucket());
                        output.accept(ModFluids.PRESSURIZED_STEAM_BUCKET.get());
                        output.accept(ModFluids.SUPERCRITICAL_STEAM_BUCKET.get());
                        output.accept(ModFluids.HELIUM_3_BUCKET.get());
                        output.accept(ModFluids.VENT_GAS_BUCKET.get());
                    })
                    .build()
    );

    private ModCreativeTabs() {
    }

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }
}
