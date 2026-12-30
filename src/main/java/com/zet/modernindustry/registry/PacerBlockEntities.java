package com.zet.modernindustry.registry;

import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.pacer.CavityDissolverBlockEntity;
import com.zet.modernindustry.power.pacer.FlashExchangerBlockEntity;
import com.zet.modernindustry.power.pacer.GasScrubberBlockEntity;
import com.zet.modernindustry.power.pacer.HeatExchangerBlockEntity;
import com.zet.modernindustry.power.pacer.MegaTurbineBlockEntity;
import com.zet.modernindustry.power.pacer.MegaTurbineCasingBlock;
import com.zet.modernindustry.power.pacer.MegaTurbineShaftBlockEntity;
import com.zet.modernindustry.power.pacer.PacerConsoleBlockEntity;
import com.zet.modernindustry.power.pacer.PacerPortBlockEntity;
import com.zet.modernindustry.power.pacer.PressureReliefValveBlockEntity;
import com.zet.modernindustry.power.pacer.ThermalAccumulatorBlockEntity;
import com.zet.modernindustry.power.pacer.WellheadFlangeBlockEntity;

public final class PacerBlockEntities {
    public static final BlockEntityEntry<PacerConsoleBlockEntity> PACER_CONSOLE = ModernIndustry.REGISTRATE
            .blockEntity("pacer_console", PacerConsoleBlockEntity::new)
            .validBlocks(PacerBlocks.PACER_CONSOLE)
            .register();

    public static final BlockEntityEntry<PacerPortBlockEntity> PACER_PORT = ModernIndustry.REGISTRATE
            .blockEntity("pacer_port", PacerPortBlockEntity::new)
            .validBlocks(PacerBlocks.BLAST_VALVE, PacerBlocks.SPRAY_NOZZLE,
                    PacerBlocks.DROP_BREECH, PacerBlocks.SUMP_DRAIN)
            .register();

    public static final BlockEntityEntry<HeatExchangerBlockEntity> HEAT_EXCHANGER = ModernIndustry.REGISTRATE
            .blockEntity("heat_exchanger", HeatExchangerBlockEntity::new)
            .validBlocks(PacerBlocks.HEAT_EXCHANGER)
            .register();

    public static final BlockEntityEntry<GasScrubberBlockEntity> GAS_SCRUBBER = ModernIndustry.REGISTRATE
            .blockEntity("gas_scrubber", GasScrubberBlockEntity::new)
            .validBlocks(PacerBlocks.GAS_SCRUBBER)
            .register();

    public static final BlockEntityEntry<MegaTurbineBlockEntity> MEGA_TURBINE = ModernIndustry.REGISTRATE
            .blockEntity("mega_turbine", MegaTurbineBlockEntity::new)
            .validBlocks(PacerBlocks.MEGA_TURBINE)
            .register();

    public static final BlockEntityEntry<MegaTurbineCasingBlock.Fitting> MEGA_TURBINE_CASING = ModernIndustry.REGISTRATE
            .blockEntity("mega_turbine_casing", MegaTurbineCasingBlock.Fitting::new)
            .validBlocks(PacerBlocks.MEGA_TURBINE_CASING)
            .register();

    public static final BlockEntityEntry<MegaTurbineShaftBlockEntity> MEGA_TURBINE_SHAFT = ModernIndustry.REGISTRATE
            .blockEntity("mega_turbine_shaft", MegaTurbineShaftBlockEntity::new)
            .validBlocks(PacerBlocks.MEGA_TURBINE_SHAFT)
            .register();

    public static final BlockEntityEntry<WellheadFlangeBlockEntity> WELLHEAD_FLANGE = ModernIndustry.REGISTRATE
            .blockEntity("wellhead_flange", WellheadFlangeBlockEntity::new)
            .validBlocks(PacerBlocks.WELLHEAD_FLANGE)
            .register();

    public static final BlockEntityEntry<CavityDissolverBlockEntity> CAVITY_DISSOLVER = ModernIndustry.REGISTRATE
            .blockEntity("cavity_dissolver", CavityDissolverBlockEntity::new)
            .validBlocks(PacerBlocks.CAVITY_DISSOLVER)
            .register();

    public static final BlockEntityEntry<PressureReliefValveBlockEntity> PRESSURE_RELIEF_VALVE = ModernIndustry.REGISTRATE
            .blockEntity("pressure_relief_valve", PressureReliefValveBlockEntity::new)
            .validBlocks(PacerBlocks.PRESSURE_RELIEF_VALVE)
            .register();

    public static final BlockEntityEntry<FlashExchangerBlockEntity> FLASH_EXCHANGER = ModernIndustry.REGISTRATE
            .blockEntity("flash_exchanger", FlashExchangerBlockEntity::new)
            .validBlocks(PacerBlocks.FLASH_EXCHANGER)
            .register();

    public static final BlockEntityEntry<ThermalAccumulatorBlockEntity> THERMAL_ACCUMULATOR = ModernIndustry.REGISTRATE
            .blockEntity("thermal_accumulator", ThermalAccumulatorBlockEntity::new)
            .validBlocks(PacerBlocks.THERMAL_ACCUMULATOR)
            .register();

    private PacerBlockEntities() {}
    public static void register() {}
}
