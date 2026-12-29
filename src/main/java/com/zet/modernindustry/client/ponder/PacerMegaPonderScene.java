package com.zet.modernindustry.client.ponder;

import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlock;
import com.zet.modernindustry.datagen.PacerStories;
import com.zet.modernindustry.power.pacer.MegaTurbineBlockEntity;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.PacerBlocks;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

public final class PacerMegaPonderScene {
    private PacerMegaPonderScene() {}

    public static void program(SceneBuilder builder, SceneBuildingUtil util) {
        var lesson = new PacerScene(PacerStories.MEGA, builder, util, 9, .70f, -1.9f);
        var scene = lesson.scene;
        var select = util.select();
        var bearing = util.grid().at(4, 5, 2);
        var megaShaft = bearing.north();
        var output = megaShaft.north();
        var inlet = bearing.above(3);
        var exhaust = bearing.below(3);
        var buffer = exhaust.below();
        var sensor = buffer.west();
        var network = select.fromTo(output, bearing);
        var outerFrame = select.fromTo(2, 3, 2, 6, 7, 2).substract(select.fromTo(3, 4, 2, 5, 6, 2));

        lesson.reveal(bearing);
        scene.idle(12);
        lesson.caption(1, bearing, PonderPalette.WHITE, 108);
        scene.idle(115);
        scene.world().showSection(outerFrame, Direction.DOWN);
        scene.idle(14);
        scene.world().modifyBlockEntityNBT(select.position(bearing), MegaTurbineBlockEntity.class,
                tag -> tag.putBoolean("Assembled", true));
        scene.effects().indicateSuccess(bearing);
        lesson.outline(outerFrame, PonderPalette.GREEN, "ring", 100);
        lesson.caption(2, bearing.above(2), PonderPalette.GREEN, 104);
        scene.idle(112);
        lesson.reveal(inlet);
        lesson.item(inlet, ModFluids.STEAM_BUCKET.get());
        lesson.outline(inlet, PonderPalette.INPUT, "steam_in", 95);
        lesson.caption(3, bearing.above(2), PonderPalette.INPUT, 108);
        scene.idle(47);
        lesson.reveal(exhaust);
        lesson.outline(exhaust, PonderPalette.BLUE, "exhaust_out", 60);
        lesson.item(exhaust, ModFluids.SPENT_STEAM_BUCKET.get());
        scene.idle(55);
        lesson.reveal(buffer);
        lesson.reveal(megaShaft);
        lesson.reveal(output);
        lesson.item(megaShaft, PacerBlocks.MEGA_TURBINE_SHAFT.get());
        scene.world().setKineticSpeed(select.position(inlet).add(select.position(exhaust)), 32);
        scene.world().setKineticSpeed(network, 64);
        scene.effects().rotationSpeedIndicator(output);
        scene.idle(18);
        lesson.caption(4, megaShaft, PonderPalette.OUTPUT, 108);
        scene.idle(116);
        scene.world().modifyBlockEntity(buffer, FluidTankBlockEntity.class, be -> {
            var tank = be.getTankInventory();
            tank.fill(new FluidStack((Fluid) ModFluids.SPENT_STEAM.getSource(), tank.getCapacity()), FluidAction.EXECUTE);
        });
        scene.world().setKineticSpeed(select.position(exhaust), 0);
        scene.world().setKineticSpeed(network, 0);
        lesson.outline(buffer, PonderPalette.RED, "exhaust_full", 95);
        lesson.caption(5, exhaust, PonderPalette.RED, 89);
        scene.idle(99);
        lesson.reveal(sensor);
        scene.effects().indicateRedstone(sensor);
        lesson.caption(6, sensor, PonderPalette.GREEN, 112);
        scene.idle(54);
        scene.world().modifyBlockEntity(buffer, FluidTankBlockEntity.class, be -> {
            var tank = be.getTankInventory();
            tank.drain(tank.getCapacity(), FluidAction.EXECUTE);
        });
        scene.world().modifyBlock(sensor, state -> state.setValue(ThresholdSwitchBlock.LEVEL, 0), false);
        scene.world().setKineticSpeed(select.position(exhaust), 32);
        scene.world().setKineticSpeed(network, 64);
        scene.effects().indicateSuccess(exhaust);
        scene.idle(70);
        scene.markAsFinished();
    }
}
