package com.zet.modernindustry.registry;

import java.util.List;

import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.data.SharedProperties;
import com.simibubi.create.foundation.data.TagGen;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.client.render.PacerConnectedTextures;
import com.zet.modernindustry.power.pacer.ArmoredViewportBlock;
import com.zet.modernindustry.power.pacer.BoreholeCasingBlock;
import com.zet.modernindustry.power.pacer.CavityDissolverBlock;
import com.zet.modernindustry.power.pacer.FlashExchangerBlock;
import com.zet.modernindustry.power.pacer.GasScrubberBlock;
import com.zet.modernindustry.power.pacer.HeatExchangerBlock;
import com.zet.modernindustry.power.pacer.MegaTurbineBlock;
import com.zet.modernindustry.power.pacer.MegaTurbineCasingBlock;
import com.zet.modernindustry.power.pacer.MegaTurbineShaftBlock;
import com.zet.modernindustry.power.pacer.PacerConsoleBlock;
import com.zet.modernindustry.power.pacer.PacerNozzleBlock;
import com.zet.modernindustry.power.pacer.PacerPartBlock;
import com.zet.modernindustry.power.pacer.PacerPortBlock;
import com.zet.modernindustry.power.pacer.PressureReliefValveBlock;
import com.zet.modernindustry.power.pacer.ThermalAccumulatorBlock;
import com.zet.modernindustry.power.pacer.WellheadFlangeBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class PacerBlocks {
    public static final BlockEntry<Block> ROCK_SALT = ModernIndustry.REGISTRATE
            .block("rock_salt", Block::new)
            .initialProperties(() -> Blocks.STONE)
            .properties(p -> p.strength(2.5F))
            .transform(TagGen.pickaxeOnly()).simpleItem().register();

    public static final BlockEntry<PacerPartBlock> CAVITY_LINER = ModernIndustry.REGISTRATE
            .block("cavity_liner", PacerPartBlock::new)
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.strength(5, 1200))
            .onRegister(CreateRegistrate.connectedTextures(() -> PacerConnectedTextures.liner()))
            .transform(TagGen.pickaxeOnly()).simpleItem().register();

    public static final BlockEntry<ArmoredViewportBlock> ARMORED_VIEWPORT = ModernIndustry.REGISTRATE
            .block("armored_viewport", ArmoredViewportBlock::new)
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.noOcclusion().strength(5, 1200)
                    .lightLevel(s -> heatLight(s.getValue(ArmoredViewportBlock.HEAT_LEVEL)))
                    .isViewBlocking((s, l, p0) -> false).isSuffocating((s, l, p0) -> false))
            .onRegister(CreateRegistrate.connectedTextures(() -> PacerConnectedTextures.viewport()))
            .transform(TagGen.pickaxeOnly()).simpleItem().register();

    public static final BlockEntry<PacerPortBlock> DROP_BREECH = ModernIndustry.REGISTRATE
            .block("drop_breech", PacerPortBlock::new)
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.noOcclusion().strength(5, 1200))
            .transform(TagGen.pickaxeOnly()).simpleItem().register();

    public static final BlockEntry<PacerNozzleBlock> SPRAY_NOZZLE = ModernIndustry.REGISTRATE
            .block("spray_nozzle", PacerNozzleBlock::new)
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.noOcclusion().strength(5, 1200))
            .transform(TagGen.pickaxeOnly()).simpleItem().register();

    public static final BlockEntry<PacerPortBlock> SUMP_DRAIN = ModernIndustry.REGISTRATE
            .block("sump_drain", PacerPortBlock::new)
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.noOcclusion().strength(5, 1200))
            .transform(TagGen.pickaxeOnly()).simpleItem().register();

    public static final BlockEntry<PacerPortBlock> BLAST_VALVE = ModernIndustry.REGISTRATE
            .block("blast_valve", PacerPortBlock::new)
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.noOcclusion().strength(5, 1200))
            .transform(TagGen.pickaxeOnly()).simpleItem().register();

    public static final BlockEntry<PacerConsoleBlock> PACER_CONSOLE = ModernIndustry.REGISTRATE
            .block("pacer_console", PacerConsoleBlock::new)
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.noOcclusion().strength(5, 1200))
            .transform(TagGen.pickaxeOnly()).simpleItem().register();

    public static final BlockEntry<HeatExchangerBlock> HEAT_EXCHANGER = ModernIndustry.REGISTRATE
            .block("heat_exchanger", HeatExchangerBlock::new)
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.noOcclusion().strength(4, 8))
            .transform(TagGen.pickaxeOnly()).simpleItem().register();

    public static final BlockEntry<GasScrubberBlock> GAS_SCRUBBER = ModernIndustry.REGISTRATE
            .block("gas_scrubber", GasScrubberBlock::new)
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.noOcclusion().strength(4, 8))
            .transform(TagGen.pickaxeOnly()).simpleItem().register();

    public static final BlockEntry<MegaTurbineBlock> MEGA_TURBINE = ModernIndustry.REGISTRATE
            .block("mega_turbine", MegaTurbineBlock::new)
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.noOcclusion().strength(4, 8))
            .transform(TagGen.pickaxeOnly()).simpleItem().register();

    public static final BlockEntry<MegaTurbineCasingBlock> MEGA_TURBINE_CASING = ModernIndustry.REGISTRATE
            .block("mega_turbine_casing", MegaTurbineCasingBlock::new)
            .onRegister(CreateRegistrate.connectedTextures(() -> PacerConnectedTextures.turbineCasing()))
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.noOcclusion().strength(4, 8))
            .transform(TagGen.pickaxeOnly()).simpleItem().register();

    public static final BlockEntry<MegaTurbineShaftBlock> MEGA_TURBINE_SHAFT = ModernIndustry.REGISTRATE
            .block("mega_turbine_shaft", MegaTurbineShaftBlock::new)
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.noOcclusion().strength(4, 8))
            .transform(TagGen.pickaxeOnly()).simpleItem().register();

    public static final BlockEntry<BoreholeCasingBlock> BOREHOLE_CASING = ModernIndustry.REGISTRATE
            .block("borehole_casing", BoreholeCasingBlock::new)
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.noOcclusion().strength(5, 1200)
                    .lightLevel(s -> heatLight(s.getValue(BoreholeCasingBlock.HEAT_LEVEL)))
                    .isViewBlocking((s, l, p0) -> false))
            .transform(TagGen.pickaxeOnly()).simpleItem().register();

    public static final BlockEntry<WellheadFlangeBlock> WELLHEAD_FLANGE = ModernIndustry.REGISTRATE
            .block("wellhead_flange", WellheadFlangeBlock::new)
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.noOcclusion().strength(5, 1200))
            .transform(TagGen.pickaxeOnly()).simpleItem().register();

    public static final BlockEntry<CavityDissolverBlock> CAVITY_DISSOLVER = ModernIndustry.REGISTRATE
            .block("cavity_dissolver", CavityDissolverBlock::new)
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.noOcclusion().strength(4, 8))
            .transform(TagGen.pickaxeOnly()).simpleItem().register();

    public static final BlockEntry<PressureReliefValveBlock> PRESSURE_RELIEF_VALVE = ModernIndustry.REGISTRATE
            .block("pressure_relief_valve", PressureReliefValveBlock::new)
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.noOcclusion().strength(4, 8))
            .transform(TagGen.pickaxeOnly()).simpleItem().register();

    public static final BlockEntry<FlashExchangerBlock> FLASH_EXCHANGER = ModernIndustry.REGISTRATE
            .block("flash_exchanger", FlashExchangerBlock::new)
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.strength(4, 8))
            .onRegister(CreateRegistrate.connectedTextures(() -> PacerConnectedTextures.exchanger()))
            .transform(TagGen.pickaxeOnly()).simpleItem().register();

    public static final BlockEntry<ThermalAccumulatorBlock> THERMAL_ACCUMULATOR = ModernIndustry.REGISTRATE
            .block("thermal_accumulator", ThermalAccumulatorBlock::new)
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.strength(5, 1200))
            .onRegister(CreateRegistrate.connectedTextures(() -> PacerConnectedTextures.accumulator()))
            .transform(TagGen.pickaxeOnly()).simpleItem().register();

    public static List<Block> allBlocks() {
        return List.of(ROCK_SALT.get(), CAVITY_LINER.get(), ARMORED_VIEWPORT.get(),
                DROP_BREECH.get(), SPRAY_NOZZLE.get(), SUMP_DRAIN.get(), BLAST_VALVE.get(),
                PACER_CONSOLE.get(), HEAT_EXCHANGER.get(), GAS_SCRUBBER.get(),
                MEGA_TURBINE.get(), MEGA_TURBINE_CASING.get(), MEGA_TURBINE_SHAFT.get(),
                BOREHOLE_CASING.get(), WELLHEAD_FLANGE.get(), CAVITY_DISSOLVER.get(),
                PRESSURE_RELIEF_VALVE.get(), FLASH_EXCHANGER.get(), THERMAL_ACCUMULATOR.get());
    }

    private static int heatLight(int level) {
        return switch (level) {
            case 1 -> 4;
            case 2 -> 8;
            case 3 -> 12;
            case 4 -> 15;
            default -> 0;
        };
    }

    private PacerBlocks() {}
    public static void register() {}
}
