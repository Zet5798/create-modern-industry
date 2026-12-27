package com.zet.modernindustry.registry;

import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.machine.centrifuge.CentrifugeBlockEntity;
import com.zet.modernindustry.machine.electrolyzer.ElectrolyzerBlockEntity;
import com.zet.modernindustry.machine.electrorefining.ElectrorefiningCellBlockEntity;
import com.zet.modernindustry.machine.hydraulicpress.HydraulicPressBlockEntity;
import com.zet.modernindustry.machine.precisionassembler.PrecisionAssemblerBlockEntity;
import com.zet.modernindustry.power.FuelBurnerBlockEntity;
import com.zet.modernindustry.power.FuelEngineBlockEntity;
import com.zet.modernindustry.power.IndustrialTurbineBlockEntity;
import com.zet.modernindustry.power.ReactionVatBlockEntity;

/**
 * Block entity registry, following Create's {@code AllBlockEntities} pattern.
 */
public final class ModBlockEntities {

    private static final CreateRegistrate REGISTRATE = ModernIndustry.REGISTRATE;

    public static final BlockEntityEntry<HydraulicPressBlockEntity> HYDRAULIC_PRESS = REGISTRATE
            .blockEntity("hydraulic_press", HydraulicPressBlockEntity::new)
            .validBlocks(ModBlocks.HYDRAULIC_PRESS)
            .register();

    public static final BlockEntityEntry<ElectrolyzerBlockEntity> ELECTROLYZER = REGISTRATE
            .blockEntity("electrolyzer", ElectrolyzerBlockEntity::new)
            .validBlocks(ModBlocks.ELECTROLYZER)
            .register();

    public static final BlockEntityEntry<ElectrorefiningCellBlockEntity> ELECTROREFINING_CELL = REGISTRATE
            .blockEntity("electrorefining_cell", ElectrorefiningCellBlockEntity::new)
            .validBlocks(ModBlocks.ELECTROREFINING_CELL)
            .register();

    public static final BlockEntityEntry<CentrifugeBlockEntity> CENTRIFUGE = REGISTRATE
            .blockEntity("centrifuge", CentrifugeBlockEntity::new)
            .validBlocks(ModBlocks.CENTRIFUGE)
            .register();

    public static final BlockEntityEntry<PrecisionAssemblerBlockEntity> PRECISION_ASSEMBLER = REGISTRATE
            .blockEntity("precision_assembler", PrecisionAssemblerBlockEntity::new)
            .validBlocks(ModBlocks.PRECISION_ASSEMBLER)
            .register();

    public static final BlockEntityEntry<ReactionVatBlockEntity> REACTION_VAT = REGISTRATE
            .blockEntity("reaction_vat", ReactionVatBlockEntity::new)
            .validBlocks(ModBlocks.REACTION_VAT)
            .register();

    public static final BlockEntityEntry<FuelBurnerBlockEntity> FUEL_BURNER = REGISTRATE
            .blockEntity("fuel_burner", FuelBurnerBlockEntity::new)
            .validBlocks(ModBlocks.FUEL_BURNER)
            .register();

    public static final BlockEntityEntry<IndustrialTurbineBlockEntity> INDUSTRIAL_TURBINE = REGISTRATE
            .blockEntity("industrial_turbine", IndustrialTurbineBlockEntity::new)
            .validBlocks(ModBlocks.INDUSTRIAL_TURBINE)
            .register();

    public static final BlockEntityEntry<FuelEngineBlockEntity> FUEL_ENGINE = REGISTRATE
            .blockEntity("fuel_engine", FuelEngineBlockEntity::new)
            .validBlocks(ModBlocks.FUEL_ENGINE)
            .register();

    private ModBlockEntities() {
    }

    public static void register() {
    }
}
