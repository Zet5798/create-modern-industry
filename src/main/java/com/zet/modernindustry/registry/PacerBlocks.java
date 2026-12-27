package com.zet.modernindustry.registry;

import java.util.List;

import com.simibubi.create.foundation.data.SharedProperties;
import com.simibubi.create.foundation.data.TagGen;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.pacer.GasScrubberBlock;
import com.zet.modernindustry.power.pacer.HeatExchangerBlock;
import com.zet.modernindustry.power.pacer.MegaTurbineBlock;
import com.zet.modernindustry.power.pacer.MegaTurbineCasingBlock;
import com.zet.modernindustry.power.pacer.MegaTurbineShaftBlock;
import com.zet.modernindustry.power.pacer.PacerConsoleBlock;
import com.zet.modernindustry.power.pacer.PacerNozzleBlock;
import com.zet.modernindustry.power.pacer.PacerPartBlock;
import com.zet.modernindustry.power.pacer.PacerPortBlock;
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
            .properties(p -> p.noOcclusion().strength(5, 1200))
            .transform(TagGen.pickaxeOnly()).simpleItem().register();

    public static final BlockEntry<PacerPartBlock> ARMORED_VIEWPORT = ModernIndustry.REGISTRATE
            .block("armored_viewport", PacerPartBlock::new)
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.noOcclusion().strength(5, 1200).isViewBlocking((s, l, p0) -> false).isSuffocating((s, l, p0) -> false))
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
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.noOcclusion().strength(4, 8))
            .transform(TagGen.pickaxeOnly()).simpleItem().register();

    public static final BlockEntry<MegaTurbineShaftBlock> MEGA_TURBINE_SHAFT = ModernIndustry.REGISTRATE
            .block("mega_turbine_shaft", MegaTurbineShaftBlock::new)
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.noOcclusion().strength(4, 8))
            .transform(TagGen.pickaxeOnly()).simpleItem().register();

    public static List<Block> allBlocks() {
        return List.of(ROCK_SALT.get(), CAVITY_LINER.get(), ARMORED_VIEWPORT.get(),
                DROP_BREECH.get(), SPRAY_NOZZLE.get(), SUMP_DRAIN.get(), BLAST_VALVE.get(),
                PACER_CONSOLE.get(), HEAT_EXCHANGER.get(), GAS_SCRUBBER.get(),
                MEGA_TURBINE.get(), MEGA_TURBINE_CASING.get(), MEGA_TURBINE_SHAFT.get());
    }

    private PacerBlocks() {}
    public static void register() {}
}
