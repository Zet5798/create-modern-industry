package com.zet.modernindustry.client.ponder;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.fluids.pipes.valve.FluidValveBlock;
import com.simibubi.create.content.fluids.pipes.valve.FluidValveBlockEntity;
import com.zet.modernindustry.datagen.PacerStories;
import com.zet.modernindustry.power.pacer.PacerPortBlockEntity;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** Dedicated walkthrough of Manual mode wiring, two-pulse timing, and edge-case interlocks. */
public final class PacerManualPonderScene {
    private PacerManualPonderScene() {}

    public static void program(SceneBuilder builder, SceneBuildingUtil util) {
        var lesson = new PacerScene(PacerStories.MANUAL, builder, util, 9, .82f, -1.15f);
        var scene = lesson.scene;
        var select = util.select();

        var console = util.grid().at(4, 3, 3);
        var scrubber = util.grid().at(4, 3, 2);
        var scrubberShaft = util.grid().at(3, 3, 2);
        var button = util.grid().at(4, 2, 2);
        var transmitter = util.grid().at(4, 3, 1);
        var breech = util.grid().at(4, 4, 4);
        var release = breech.above();

        var valve = util.grid().at(4, 2, 5);
        var gearshift = util.grid().at(3, 2, 5);
        var valveShaft = util.grid().at(2, 2, 5);
        var receiver = util.grid().at(3, 2, 4);
        var links = select.position(transmitter).add(select.position(receiver)).add(select.position(gearshift));

        // 1. Vertical Fluid Valve + Gearshift drive
        lesson.reveal(select.fromTo(valve.below(), valve.above()), Direction.DOWN);
        lesson.reveal(select.fromTo(valveShaft, gearshift), Direction.EAST);
        scene.world().setKineticSpeed(select.fromTo(valveShaft, gearshift).add(select.position(valve.below())), 32);
        scene.world().modifyBlockEntity(valve.above(), PacerPortBlockEntity.class, be -> be.previewValve(false));
        driveValve(lesson, util, valve, true);
        scene.effects().rotationDirectionIndicator(valve);
        lesson.caption(1, valve, PonderPalette.OUTPUT, 120);
        scene.idle(130);

        // 2. Console + Gas Scrubber side shaft
        lesson.reveal(select.fromTo(breech.below(3), breech.below()), Direction.UP);
        lesson.reveal(console);
        lesson.reveal(select.fromTo(scrubberShaft, scrubber), Direction.EAST);
        scene.world().setKineticSpeed(select.fromTo(scrubberShaft, scrubber), 32);
        scene.effects().rotationSpeedIndicator(scrubberShaft);
        lesson.caption(2, scrubber, PonderPalette.INPUT, 105);
        scene.idle(115);

        // 3. Cycle modes with a Wrench before covering the front with a Link
        scene.overlay().showControls(util.vector().topOf(scrubber.above()), Pointing.DOWN, 52)
                .rightClick().withItem(AllItems.WRENCH.asStack());
        lesson.caption(3, scrubber, PonderPalette.BLUE, 120);
        scene.idle(130);

        // 4. Redstone Links (transmitter on scrubber, receiver on gearshift)
        lesson.reveal(transmitter);
        lesson.reveal(receiver);
        scene.overlay().showControls(util.vector().topOf(receiver.above()), Pointing.DOWN, 52)
                .rightClick().withItem(AllItems.WRENCH.asStack());
        lesson.caption(4, receiver, PonderPalette.RED, 125);
        scene.idle(135);

        // 5. Rising-edge button input beneath the scrubber
        lesson.reveal(button);
        lesson.outline(button, PonderPalette.BLUE, "pulse1", 105);
        lesson.caption(5, button, PonderPalette.INPUT, 110);
        scene.idle(120);

        // 6. Pulse 1: spray while charge remains unspent
        lesson.outline(button, PonderPalette.BLUE, "pulse1", 105);
        lesson.caption(6, button, PonderPalette.GREEN, 115);
        scene.idle(10);
        pulse(lesson, util, button);
        scene.idle(20);
        scene.world().toggleRedstonePower(links);
        scene.effects().indicateRedstone(transmitter);
        scene.effects().indicateRedstone(receiver);
        scene.idle(95);

        // 7. Keep the separate release input off until the valve is sealed.
        driveValve(lesson, util, valve, false);
        scene.world().modifyBlockEntity(valve.above(), PacerPortBlockEntity.class, be -> be.previewValve(true));
        scene.effects().rotationDirectionIndicator(valve);
        lesson.outline(breech, PonderPalette.RED, "pulse2_wait", 105);
        lesson.caption(7, valve, PonderPalette.RED, 115);
        scene.idle(115);

        // 8. Full reverse seal confirmed
        scene.effects().indicateSuccess(valve.above());
        lesson.outline(breech, PonderPalette.GREEN, "pulse2_ok", 105);
        lesson.caption(8, valve.above(), PonderPalette.GREEN, 115);
        scene.idle(125);

        // 9. Pulse 2: release charge, hold, then reopen
        lesson.reveal(breech);
        lesson.reveal(release);
        lesson.outline(release, PonderPalette.OUTPUT, "pulse2_fire", 100);
        lesson.caption(9, release, PonderPalette.OUTPUT, 125);
        scene.idle(10);
        pulse(lesson, util, release);
        scene.effects().indicateSuccess(breech);
        for (int tick = 0; tick <= 28; tick++) {
            float t = tick / 28f;
            scene.world().modifyBlockEntity(breech, PacerPortBlockEntity.class, be -> be.previewDrop(t, 3, false));
            scene.idle(1);
        }
        scene.world().modifyBlockEntity(breech, PacerPortBlockEntity.class, be -> be.previewDrop(-1, 0, false));
        scene.idle(26);
        scene.world().toggleRedstonePower(links);
        driveValve(lesson, util, valve, true);
        scene.world().modifyBlockEntity(valve.above(), PacerPortBlockEntity.class, be -> be.previewValve(false));
        scene.effects().rotationDirectionIndicator(valve);
        scene.idle(55);

        // 10. Edge cases + safe empty-hand cancellation to Standby
        scene.overlay().showControls(util.vector().topOf(scrubber.above()), Pointing.DOWN, 52).rightClick();
        lesson.caption(10, scrubber, PonderPalette.WHITE, 125);
        scene.idle(135);

        scene.markAsFinished();
    }

    private static void pulse(PacerScene lesson, SceneBuildingUtil util, BlockPos button) {
        var scene = lesson.scene;
        scene.world().toggleRedstonePower(util.select().position(button));
        scene.effects().indicateRedstone(button);
        scene.idle(10);
        scene.world().toggleRedstonePower(util.select().position(button));
    }

    private static void driveValve(PacerScene lesson, SceneBuildingUtil util, BlockPos valve, boolean open) {
        var scene = lesson.scene;
        scene.world().modifyBlockEntityNBT(util.select().position(valve), FluidValveBlockEntity.class, tag -> {
            tag.putFloat("Speed", open ? 32 : -32);
            var pointer = tag.getCompound("Pointer");
            pointer.putFloat("Target", open ? 1 : 0);
            pointer.putFloat("Speed", .1f);
            tag.put("Pointer", pointer);
        });
        scene.idle(10);
        scene.world().modifyBlock(valve, state -> state.setValue(FluidValveBlock.ENABLED, open), false);
    }
}
