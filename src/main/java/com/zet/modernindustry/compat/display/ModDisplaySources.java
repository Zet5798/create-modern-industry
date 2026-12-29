package com.zet.modernindustry.compat.display;

import java.util.List;

import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import com.tterrag.registrate.util.entry.RegistryEntry;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.machine.IndustrialMachineBlockEntity;
import com.zet.modernindustry.power.FuelBurnerBlockEntity;
import com.zet.modernindustry.power.FuelEngineBlockEntity;
import com.zet.modernindustry.power.IndustrialTurbineBlockEntity;
import com.zet.modernindustry.power.ReactionVatBlockEntity;
import com.zet.modernindustry.power.pacer.GasScrubberBlockEntity;
import com.zet.modernindustry.power.pacer.HeatExchangerBlockEntity;
import com.zet.modernindustry.power.pacer.MegaTurbineBlockEntity;
import com.zet.modernindustry.power.pacer.PacerConsoleBlockEntity;
import com.zet.modernindustry.power.pacer.PressureReliefValveBlockEntity;
import com.zet.modernindustry.power.pacer.WellheadFlangeBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.PacerBlocks;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Create Display Link sources so players can build real factory control rooms.
 */
public final class ModDisplaySources {

    public static final RegistryEntry<DisplaySource, ReactionVatDisplaySource> REACTION_VAT =
            ModernIndustry.REGISTRATE.displaySource("reaction_vat", ReactionVatDisplaySource::new).register();

    public static final RegistryEntry<DisplaySource, FuelBurnerDisplaySource> FUEL_BURNER =
            ModernIndustry.REGISTRATE.displaySource("fuel_burner", FuelBurnerDisplaySource::new).register();

    public static final RegistryEntry<DisplaySource, IndustrialTurbineDisplaySource> INDUSTRIAL_TURBINE =
            ModernIndustry.REGISTRATE.displaySource("industrial_turbine", IndustrialTurbineDisplaySource::new).register();

    public static final RegistryEntry<DisplaySource, FuelEngineDisplaySource> FUEL_ENGINE =
            ModernIndustry.REGISTRATE.displaySource("fuel_engine", FuelEngineDisplaySource::new).register();

    public static final RegistryEntry<DisplaySource, IndustrialMachineDisplaySource> INDUSTRIAL_MACHINE =
            ModernIndustry.REGISTRATE.displaySource("industrial_machine", IndustrialMachineDisplaySource::new).register();

    public static final RegistryEntry<DisplaySource, PacerDisplaySource> PACER =
            ModernIndustry.REGISTRATE.displaySource("pacer", PacerDisplaySource::new).register();

    private ModDisplaySources() {
    }

    public static void register() {
    }

    public static void bindBlocks() {
        DisplaySource.BY_BLOCK.add(PacerBlocks.PACER_CONSOLE.get(), PACER.get());
        DisplaySource.BY_BLOCK.add(PacerBlocks.WELLHEAD_FLANGE.get(), PACER.get());
        DisplaySource.BY_BLOCK.add(PacerBlocks.PRESSURE_RELIEF_VALVE.get(), PACER.get());
        DisplaySource.BY_BLOCK.add(PacerBlocks.HEAT_EXCHANGER.get(), PACER.get());
        DisplaySource.BY_BLOCK.add(PacerBlocks.MEGA_TURBINE.get(), PACER.get());
        DisplaySource.BY_BLOCK.add(PacerBlocks.GAS_SCRUBBER.get(), PACER.get());
        DisplaySource.BY_BLOCK.add(ModBlocks.REACTION_VAT.get(), REACTION_VAT.get());
        DisplaySource.BY_BLOCK.add(ModBlocks.FUEL_BURNER.get(), FUEL_BURNER.get());
        DisplaySource.BY_BLOCK.add(ModBlocks.INDUSTRIAL_TURBINE.get(), INDUSTRIAL_TURBINE.get());
        DisplaySource.BY_BLOCK.add(ModBlocks.FUEL_ENGINE.get(), FUEL_ENGINE.get());
        DisplaySource.BY_BLOCK.add(ModBlocks.HYDRAULIC_PRESS.get(), INDUSTRIAL_MACHINE.get());
        DisplaySource.BY_BLOCK.add(ModBlocks.ELECTROLYZER.get(), INDUSTRIAL_MACHINE.get());
        DisplaySource.BY_BLOCK.add(ModBlocks.ELECTROREFINING_CELL.get(), INDUSTRIAL_MACHINE.get());
        DisplaySource.BY_BLOCK.add(ModBlocks.CENTRIFUGE.get(), INDUSTRIAL_MACHINE.get());
        DisplaySource.BY_BLOCK.add(ModBlocks.PRECISION_ASSEMBLER.get(), INDUSTRIAL_MACHINE.get());
    }

    public static class ReactionVatDisplaySource extends DisplaySource {
        @Override
        public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
            if (!(context.getSourceBlockEntity() instanceof ReactionVatBlockEntity vat))
                return EMPTY;
            ReactionVatBlockEntity c = vat.getControllerBE();
            if (!c.isController()) return EMPTY;
            return List.of(c.modeLabel(), c.rateLabel(),
                    Component.translatable("modernindustry.tooltip.vat.pool", c.getPoolWidth(), c.getPoolDepth(),
                            Component.translatable(c.getCoolingKey())),
                    Component.translatable("modernindustry.tooltip.vat.tanks", c.getInputAmount(), c.getOutputAmount()));
        }
    }

    public static class PacerDisplaySource extends DisplaySource {
        @Override
        public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
            return switch (context.getSourceBlockEntity()) {
                case WellheadFlangeBlockEntity head -> {
                    var c = head.displayConsole();
                    yield c == null ? List.of(Component.translatable("modernindustry.pacer.wellhead.unlinked"))
                            : List.of(c.domeLabel(), c.riserLabel(), c.status().copy(), c.modeLabel().copy());
                }
                case PressureReliefValveBlockEntity valve -> List.of(valve.sealLabel(), valve.pressureLabel());
                case PacerConsoleBlockEntity c -> List.of(c.modeLabel().copy(), c.status().copy(),
                        c.domeLabel(), c.riserLabel(),
                        Component.literal("Cold " + c.coldSalt() + " / hot " + c.hotSalt() + " mB"),
                        Component.literal("Gas " + c.gas() + " mB · " + c.chargeCount() + " charges"), c.driveLabel().copy());
                case HeatExchangerBlockEntity e -> List.of(Component.literal(e.getSteamRate() + " mB/s steam"),
                        Component.literal("Hot " + e.getHotAmount() + " / water " + e.getWaterAmount() + " mB"));
                case GasScrubberBlockEntity s -> {
                    var c = s.console();
                    var gas = Component.literal("Vent Gas " + s.getGasAmount() + " mB");
                    var rate = Component.literal(s.getRecoveryRate() + " mB/s");
                    yield c == null ? List.of(gas, rate) : List.of(gas, rate, c.modeLabel().copy(),
                            c.status().copy(), c.domeLabel(), c.riserLabel(), c.driveLabel().copy());
                }
                case MegaTurbineBlockEntity m -> List.of(Component.literal((int) m.getAllocatedSu() + " SU"),
                        Component.literal("Steam " + m.getSteamAmount() + " / spent " + m.getExhaustAmount() + " mB"));
                case null, default -> EMPTY;
            };
        }
    }

    public static class FuelBurnerDisplaySource extends DisplaySource {
        @Override
        public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
            if (!(context.getSourceBlockEntity() instanceof FuelBurnerBlockEntity burner))
                return EMPTY;
            return List.of(
                    Component.literal("Burner: " + burner.getCurrentHeat().name()),
                    Component.literal(String.format("Fuel: %d mB | O2: %d mB",
                            burner.getFuelAmount(), burner.getOxygenAmount())));
        }
    }

    public static class IndustrialTurbineDisplaySource extends DisplaySource {
        @Override
        public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
            if (!(context.getSourceBlockEntity() instanceof IndustrialTurbineBlockEntity turb))
                return EMPTY;
            return List.of(
                    Component.literal("Turbine: " + turb.getStatus().name()
                            + (turb.hasClosedLoopBonus() ? " (+25%)" : "")),
                    Component.literal(String.format("%d RPM | %d SU",
                            turb.getTargetRpm(), Math.round(turb.getAllocatedSu()))));
        }
    }

    public static class FuelEngineDisplaySource extends DisplaySource {
        @Override
        public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
            if (!(context.getSourceBlockEntity() instanceof FuelEngineBlockEntity eng))
                return EMPTY;
            return List.of(
                    Component.literal("Engine: " + eng.getFuelMode().name()),
                    Component.literal(String.format("Fuel: %d / %d mB",
                            eng.getStoredFluid().getAmount(), FuelEngineBlockEntity.TANK_CAPACITY)),
                    Component.translatable("modernindustry.tooltip.fuel_engine.output", eng.getOutputSu(), eng.getTargetRpm()),
                    Component.translatable("modernindustry.tooltip.fuel_engine.cylinders", eng.getCylinderCount(),
                            eng.getPairCount(), Integer.bitCount(eng.getIntakeMask())));
        }
    }

    public static class IndustrialMachineDisplaySource extends DisplaySource {
        @Override
        public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
            if (!(context.getSourceBlockEntity() instanceof IndustrialMachineBlockEntity be))
                return EMPTY;
            return List.of(
                    Component.literal(be.getMachineStatus().name()),
                    Component.literal(String.format("Progress: %d%%", Math.round(be.getWorkProgress() * 100.0f))));
        }
    }
}
