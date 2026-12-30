package com.zet.modernindustry.client.ponder;

import com.zet.modernindustry.datagen.PacerStories;
import com.zet.modernindustry.registry.ModFluids;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;

/** Dedicated lesson for the Thermal Accumulator battery and Threshold Switch auto-fire loop. */
public final class ThermalAccumulatorPonderScene {
    private ThermalAccumulatorPonderScene() {}

    public static void program(SceneBuilder builder, SceneBuildingUtil util) {
        var lesson = new PacerScene(PacerStories.ACCUMULATOR, builder, util, 7, .78f, -2f);
        var scene = lesson.scene;
        var select = util.select();
        var middle = util.grid().at(3, 3, 3);
        var stack = select.fromTo(middle.below(), middle.above());
        var charge = middle.above(3);
        var cold = middle.east(2);
        var hot = middle.below().north(2);
        var sw = middle.east().below();
        var pumps = select.position(charge.below()).add(select.position(middle.below(2)))
                .add(select.position(cold.west())).add(select.position(hot.south()));

        lesson.reveal(stack, Direction.DOWN);
        lesson.caption(1, stack, middle, PonderPalette.OUTPUT, 105);
        scene.idle(115);

        lesson.reveal(select.fromTo(charge, charge.below()), Direction.DOWN);
        lesson.reveal(middle.below(2));
        lesson.fillTank(charge, ModFluids.CRITICAL_MOLTEN_SALT.getSource());
        scene.world().setKineticSpeed(select.position(charge.below()).add(select.position(middle.below(2))), 32);
        lesson.item(charge, ModFluids.CRITICAL_MOLTEN_SALT.getSource().getBucket());
        lesson.line(charge, middle.above(), PonderPalette.RED, 95);
        lesson.caption(2, middle.above(), PonderPalette.WHITE, 105);
        scene.idle(115);

        lesson.reveal(select.fromTo(cold, cold.west()), Direction.EAST);
        lesson.reveal(select.fromTo(hot, hot.south()), Direction.NORTH);
        scene.world().setKineticSpeed(pumps, 32);
        lesson.fillTank(cold, ModFluids.MOLTEN_SALT.getSource());
        lesson.fillTank(hot, ModFluids.SUPERHEATED_MOLTEN_SALT.getSource());
        lesson.line(cold, middle, PonderPalette.BLUE, 100);
        lesson.item(hot, ModFluids.SUPERHEATED_MOLTEN_SALT.getSource().getBucket());
        lesson.caption(3, hot, PonderPalette.MEDIUM, 105);
        scene.idle(115);

        lesson.reveal(sw);
        scene.effects().indicateRedstone(sw);
        lesson.caption(4, sw, PonderPalette.GREEN, 105);
        scene.idle(115);
        scene.world().setKineticSpeed(pumps, 0);
        scene.markAsFinished();
    }
}
