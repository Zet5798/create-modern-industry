package com.zet.modernindustry.registry;

import com.simibubi.create.foundation.data.CreateRegistrate;

import net.neoforged.neoforge.data.event.GatherDataEvent;

/**
 * CreateRegistrate that suppresses Registrate's automatic data provider.
 * Modern Industry's datagen lives in {@code com.zet.modernindustry.datagen}
 * (see {@code ModernIndustryDataGen}) so it can share providers across all
 * entries and avoid duplicate/incomplete Registrate-generated files.
 */
public class ModernIndustryRegistrate extends CreateRegistrate {

    public ModernIndustryRegistrate(String modid) {
        super(modid);
    }

    @Override
    protected void onData(GatherDataEvent event) {
        // Handled by ModernIndustryDataGen on the mod bus.
    }
}
