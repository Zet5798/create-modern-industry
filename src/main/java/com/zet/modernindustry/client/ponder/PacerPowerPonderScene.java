package com.zet.modernindustry.client.ponder;

import com.simibubi.create.content.fluids.pipes.valve.FluidValveBlock;
import com.simibubi.create.content.fluids.pipes.valve.FluidValveBlockEntity;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.zet.modernindustry.datagen.PacerStories;
import com.zet.modernindustry.power.IndustrialTurbineBlockEntity;
import com.zet.modernindustry.power.ReactionVatBlockEntity;
import com.zet.modernindustry.power.pacer.PacerPortBlockEntity;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

public final class PacerPowerPonderScene {
    private PacerPowerPonderScene() {}

    public static void program(SceneBuilder builder, SceneBuildingUtil util) {
        var lesson = new PacerScene(PacerStories.POWER, builder, util, 9, .74f, -1.35f);
        var scene = lesson.scene;
        var select = util.select();
        var exchanger = util.grid().at(4, 3, 4);
        var hot = exchanger.south(2);
        var cold = exchanger.below(2);
        var water = exchanger.west(2);
        var header = exchanger.north(2);
        var scrubber = util.grid().at(1, 2, 5);
        var bank = select.position(header.east()).add(select.position(header.west()));

        lesson.reveal(exchanger);
        lesson.reveal(select.fromTo(hot.north(), hot), Direction.NORTH);
        tank(lesson, hot, ModFluids.SUPERHEATED_MOLTEN_SALT.getSource());
        lesson.reveal(select.fromTo(cold, cold.above()), Direction.UP);
        scene.world().setKineticSpeed(select.position(hot.north()).add(select.position(cold.above())), 32);
        lesson.item(hot, ModFluids.SUPERHEATED_MOLTEN_SALT.getSource().getBucket());
        lesson.caption(1, hot.north(), PonderPalette.INPUT, 105);
        scene.idle(115);
        lesson.reveal(select.fromTo(water, water.east()), Direction.EAST);
        tank(lesson, water, Fluids.WATER);
        scene.world().setKineticSpeed(select.position(water.east()), 32);
        lesson.item(water, Items.WATER_BUCKET);
        lesson.caption(2, exchanger.west(), PonderPalette.BLUE, 94);
        scene.idle(103);
        tank(lesson, cold, ModFluids.MOLTEN_SALT.getSource());
        lesson.reveal(select.fromTo(header, header.south()), Direction.SOUTH);
        scene.world().setKineticSpeed(select.position(header.south()), 32);
        lesson.item(header, ModFluids.STEAM_BUCKET.get());
        lesson.caption(3, exchanger, PonderPalette.OUTPUT, 106);
        scene.idle(115);
        lesson.reveal(bank, Direction.DOWN);
        scene.world().modifyBlockEntityNBT(bank, IndustrialTurbineBlockEntity.class,
                tag -> tag.putString("Status", IndustrialTurbineBlockEntity.Status.RUNNING.name()));
        scene.world().setKineticSpeed(bank, 32);
        scene.effects().rotationSpeedIndicator(header.east());
        lesson.caption(4, header, PonderPalette.WHITE, 92);
        scene.idle(102);

        Fluid spent = ModFluids.SPENT_STEAM.getSource();
        for (var turbine : new BlockPos[] {header.east(), header.west()}) {
            var vat = turbine.below(2);
            lesson.reveal(select.fromTo(vat, turbine.below()).add(select.position(vat.south())), Direction.UP);
            scene.world().setKineticSpeed(select.position(turbine.below()), 32);
            scene.world().setKineticSpeed(select.position(vat.south()), -64);
            scene.world().modifyBlockEntity(vat, ReactionVatBlockEntity.class,
                    be -> be.getFluidHandler().fill(new FluidStack(spent, 1500), FluidAction.EXECUTE));
            scene.effects().emitParticles(util.vector().topOf(vat),
                    scene.effects().simpleParticleEmitter(ParticleTypes.CLOUD, new Vec3(0, .025, -.03)), .24f, 60);
        }
        lesson.item(header.west().below(), ModFluids.SPENT_STEAM_BUCKET.get());
        lesson.caption(5, header.west().below(2), PonderPalette.BLUE, 115);
        scene.idle(56);
        lesson.item(water, Items.WATER_BUCKET);
        scene.idle(70);

        // Separate the gas branch so the front of the console stays visible.
        scene.world().hideSection(select.fromTo(2, 1, 2, 5, 3, 6)
                .substract(select.fromTo(2, 2, 5, 5, 2, 5)).substract(select.position(5, 2, 4)), Direction.DOWN);
        scene.idle(16);
        lesson.reveal(scrubber.south());
        lesson.reveal(select.fromTo(scrubber, scrubber.east()), Direction.DOWN);
        scene.world().setKineticSpeed(select.fromTo(scrubber, scrubber.east()), 32);
        scene.effects().rotationSpeedIndicator(scrubber.east());
        lesson.caption(6, scrubber, PonderPalette.INPUT, 112);
        scene.idle(122);
        lesson.reveal(select.fromTo(scrubber.above(), scrubber.above(3)), Direction.DOWN);
        scene.world().setKineticSpeed(select.position(scrubber.above()), 32);
        tank(lesson, scrubber.above(2), ModFluids.VENT_GAS.getSource());
        lesson.item(scrubber.above(), ModFluids.VENT_GAS_BUCKET.get());
        lesson.caption(7, scrubber.above(2), PonderPalette.OUTPUT, 100);
        scene.idle(50);
        lesson.item(scrubber.above(3), ModItems.HIGH_YIELD_FUSION_CAPSULE.get());
        scene.idle(60);
        lesson.reveal(scrubber.west());
        lesson.caption(8, scrubber.west(), PonderPalette.WHITE, 106);
        scene.idle(116);

        controls(lesson, util, scrubber);
        scene.markAsFinished();
    }

    private static void controls(PacerScene lesson, SceneBuildingUtil util, BlockPos scrubber) {
        var scene = lesson.scene;
        var select = util.select();
        var valve = util.grid().at(6, 2, 5);
        var drive = valve.west();
        lesson.reveal(select.fromTo(valve.below(), valve.above(2)), Direction.DOWN);
        lesson.reveal(select.fromTo(drive.west(), drive), Direction.EAST);
        scene.world().setKineticSpeed(select.fromTo(drive.west(), drive).add(select.position(valve.below())), 32);
        scene.world().modifyBlockEntity(valve.above(), PacerPortBlockEntity.class, be -> be.previewValve(false));
        driveValve(lesson, util, valve, true);
        scene.effects().rotationDirectionIndicator(valve);
        lesson.caption(9, valve, PonderPalette.OUTPUT, 120);
        scene.idle(130);
    }

    // Ponder changes speed through client NBT. Animate the pointer and switch the model at the endpoint.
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

    private static void tank(PacerScene lesson, BlockPos pos, Fluid fluid) {
        lesson.scene.world().modifyBlockEntity(pos, FluidTankBlockEntity.class,
                be -> be.getTankInventory().fill(new FluidStack(fluid, 5000), FluidAction.EXECUTE));
    }
}
