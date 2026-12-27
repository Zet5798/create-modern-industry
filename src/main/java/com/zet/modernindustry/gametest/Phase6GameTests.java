package com.zet.modernindustry.gametest;

import java.util.List;

import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.ServerAdvancementManager;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public class Phase6GameTests {

    @GameTest(template = "empty", timeoutTicks = 20)
    public void advancementsLoaded(GameTestHelper helper) {
        ServerAdvancementManager manager = helper.getLevel().getServer().getAdvancements();
        for (String id : List.of("root", "first_gas", "electrorefining", "first_component")) {
            helper.assertTrue(manager.get(ModernIndustry.asResource(id)) != null,
                    "Missing advancement modernindustry:" + id);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public void soundVolumeClamps(GameTestHelper helper) {
        helper.assertValueEqual(ModConfig.clampSoundVolume(-1.0), 0.0, "negative sound volume clamps to 0");
        helper.assertValueEqual(ModConfig.clampSoundVolume(99.0), 2.0, "huge sound volume clamps to 2");
        helper.assertValueEqual(ModConfig.clampSoundVolume(Double.NaN), 0.0, "NaN sound volume falls back to 0");
        helper.assertValueEqual(ModConfig.clampSoundVolume(0.5), 0.5, "valid sound volume is preserved");
        helper.assertValueEqual(ModConfig.SOUND_VOLUME.get(), 0.5, "default machine sound volume");
        helper.succeed();
    }
}
