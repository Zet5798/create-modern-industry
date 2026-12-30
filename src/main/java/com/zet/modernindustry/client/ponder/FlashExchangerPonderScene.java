package com.zet.modernindustry.client.ponder;

import com.zet.modernindustry.datagen.PacerStories;
import com.zet.modernindustry.registry.ModFluids;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;
import net.minecraft.world.level.material.Fluids;

/** Dedicated lesson for the multiblock Flash Heat Exchanger and 3-tier reheat cascade. */
public final class FlashExchangerPonderScene {
    private FlashExchangerPonderScene() {}

    public static void program(SceneBuilder builder, SceneBuildingUtil util) {
        var lesson = new PacerScene(PacerStories.FLASH, builder, util, 7, .91f, -1.45f);
        var scene = lesson.scene;
        var select = util.select();
        var center = util.grid().at(4, 3, 3);
        var bundle = select.fromTo(center.west().below(), center.east());
        var water = center.below().west(3);
        var hot = center.south(2);
        var steam = center.east().north(2);
        var pressure = steam.west(2);
        var ordinary = steam.west(4);
        var pumps = select.position(water.east()).add(select.position(hot.north()))
                .add(select.position(center.below(2))).add(select.position(steam.south()));

        lesson.reveal(bundle, Direction.DOWN);
        lesson.caption(1, bundle, center, PonderPalette.OUTPUT, 105);
        scene.idle(115);
        lesson.hand(center, 75);
        lesson.caption(2, center, PonderPalette.WHITE, 105);
        scene.idle(115);

        lesson.reveal(select.fromTo(water, water.east()), Direction.WEST);
        lesson.reveal(select.fromTo(hot, hot.north()), Direction.SOUTH);
        lesson.reveal(center.below(2));
        lesson.fillTank(water, Fluids.WATER);
        lesson.fillTank(hot, ModFluids.CRITICAL_MOLTEN_SALT.getSource());
        lesson.item(hot, ModFluids.CRITICAL_MOLTEN_SALT.getSource().getBucket());
        lesson.line(water, water.east(2), PonderPalette.BLUE, 100);
        lesson.line(hot, center, PonderPalette.RED, 100);
        lesson.caption(3, hot, PonderPalette.MEDIUM, 105);
        scene.idle(115);

        lesson.reveal(select.fromTo(steam, steam.south()), Direction.NORTH);
        scene.world().setKineticSpeed(pumps, 32);
        lesson.fillTank(steam, ModFluids.SUPERCRITICAL_STEAM.getSource());
        lesson.caption(4, steam, PonderPalette.GREEN, 180);
        lesson.item(steam, ModFluids.SUPERCRITICAL_STEAM_BUCKET.get());
        scene.idle(50);
        lesson.reveal(pressure);
        lesson.fillTank(pressure, ModFluids.PRESSURIZED_STEAM.getSource());
        lesson.line(steam, pressure, PonderPalette.WHITE, 50);
        lesson.item(pressure, ModFluids.PRESSURIZED_STEAM_BUCKET.get());
        scene.idle(50);
        lesson.reveal(ordinary);
        lesson.fillTank(ordinary, ModFluids.STEAM.getSource());
        lesson.line(pressure, ordinary, PonderPalette.WHITE, 50);
        lesson.item(ordinary, ModFluids.STEAM_BUCKET.get());
        scene.idle(70);
        scene.world().setKineticSpeed(pumps, 0);
        scene.markAsFinished();
    }
}
