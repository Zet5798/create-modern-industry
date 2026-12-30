package com.zet.modernindustry.power.pacer;

import com.simibubi.create.api.stress.BlockStressValues;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.registry.PacerBlockEntities;
import com.zet.modernindustry.registry.PacerBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public final class PacerPower {
    private PacerPower() {}

    public static void register(IEventBus bus) {
        bus.addListener(PacerPower::registerCapabilities);
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            BlockStressValues.IMPACTS.register(PacerBlocks.GAS_SCRUBBER.get(),
                    ModConfig::pacerGasScrubberStressImpact);
            BlockStressValues.IMPACTS.register(PacerBlocks.CAVITY_DISSOLVER.get(),
                    ModConfig::pacerDissolverStressImpact);
            BlockStressValues.IMPACTS.register(PacerBlocks.MEGA_TURBINE_SHAFT.get(), () -> 0.0);
            BlockStressValues.CAPACITIES.register(PacerBlocks.MEGA_TURBINE.get(),
                    () -> ModConfig.megaTurbineMaxSu() / MegaTurbineBlockEntity.RPM);
        }));
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, PacerBlockEntities.HEAT_EXCHANGER.get(),
                HeatExchangerBlockEntity::getFluidHandler);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, PacerBlockEntities.FLASH_EXCHANGER.get(),
                FlashExchangerBlockEntity::getFluidHandler);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, PacerBlockEntities.THERMAL_ACCUMULATOR.get(),
                ThermalAccumulatorBlockEntity::getFluidHandler);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, PacerBlockEntities.GAS_SCRUBBER.get(),
                GasScrubberBlockEntity::getFluidHandler);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, PacerBlockEntities.WELLHEAD_FLANGE.get(),
                WellheadFlangeBlockEntity::getFluidHandler);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, PacerBlockEntities.CAVITY_DISSOLVER.get(),
                CavityDissolverBlockEntity::getFluidHandler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, PacerBlockEntities.CAVITY_DISSOLVER.get(),
                CavityDissolverBlockEntity::getItemHandler);
        // Only the top-center and bottom-center outer casings (y±2) act as pipe manifolds.
        event.registerBlock(Capabilities.FluidHandler.BLOCK, (level, pos, state, be, side) -> {
            if (side != Direction.UP && side != Direction.DOWN)
                return null;
            BlockPos center = pos.relative(side.getOpposite(), 2);
            if (level.isLoaded(center) && level.getBlockEntity(center) instanceof MegaTurbineBlockEntity turbine)
                return turbine.getFluidHandler(side);
            return null;
        }, PacerBlocks.MEGA_TURBINE_CASING.get());
    }
}
