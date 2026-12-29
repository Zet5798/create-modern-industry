package com.zet.modernindustry.client.ponder;

import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.zet.modernindustry.datagen.PacerStories;
import com.zet.modernindustry.power.IndustrialTurbineBlockEntity;
import com.zet.modernindustry.power.ReactionVatBlockEntity;
import com.zet.modernindustry.registry.ModFluids;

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
        lesson.outline(select.fromTo(hot.north(), hot), PonderPalette.RED, "hot_salt", 95);
        lesson.outline(select.fromTo(cold, cold.above()), PonderPalette.BLUE, "cold_salt", 95);
        lesson.caption(1, hot.north(), PonderPalette.INPUT, 105);
        scene.idle(115);
        lesson.reveal(select.fromTo(water, water.east()), Direction.EAST);
        tank(lesson, water, Fluids.WATER);
        scene.world().setKineticSpeed(select.position(water.east()), 32);
        lesson.item(water, Items.WATER_BUCKET);
        lesson.outline(select.fromTo(water, water.east()), PonderPalette.BLUE, "water_in", 90);
        lesson.caption(2, exchanger.west(), PonderPalette.BLUE, 94);
        scene.idle(103);
        tank(lesson, cold, ModFluids.MOLTEN_SALT.getSource());
        lesson.reveal(select.fromTo(header, header.south()), Direction.SOUTH);
        scene.world().setKineticSpeed(select.position(header.south()), 32);
        lesson.item(header, ModFluids.STEAM_BUCKET.get());
        lesson.outline(select.fromTo(header, header.south()), PonderPalette.OUTPUT, "steam_out", 95);
        lesson.caption(3, exchanger, PonderPalette.OUTPUT, 106);
        scene.idle(115);
        lesson.reveal(bank, Direction.DOWN);
        scene.world().modifyBlockEntityNBT(bank, IndustrialTurbineBlockEntity.class,
                tag -> tag.putString("Status", IndustrialTurbineBlockEntity.Status.RUNNING.name()));
        scene.world().setKineticSpeed(bank, 32);
        scene.effects().rotationSpeedIndicator(header.east());
        lesson.caption(4, header, PonderPalette.WHITE, 92);
        scene.idle(102);

        var middle = header.below(2);
        var pool = select.fromTo(middle.west(), middle.east());
        lesson.reveal(pool, Direction.UP);
        for (var vat : new BlockPos[] {middle.west(), middle.east()}) {
            lesson.reveal(vat.above());
            lesson.reveal(vat.south());
            scene.world().setKineticSpeed(select.position(vat.above()), 32);
            scene.world().setKineticSpeed(select.position(vat.south()), -64);
            scene.effects().emitParticles(util.vector().topOf(vat),
                    scene.effects().simpleParticleEmitter(ParticleTypes.CLOUD, new Vec3(0, .025, -.03)), .24f, 60);
        }
        // The virtual Ponder world doesn't run the server's vat pooling tick.
        for (int x = -1; x <= 1; x++)
            scene.world().modifyBlockEntity(middle.east(x), ReactionVatBlockEntity.class, be ->
                    be.getFluidHandler().fill(new FluidStack((Fluid) ModFluids.SPENT_STEAM.getSource(), 1500), FluidAction.EXECUTE));
        lesson.item(middle.west().above(), ModFluids.SPENT_STEAM_BUCKET.get());
        lesson.caption(5, middle, PonderPalette.BLUE, 106);
        scene.idle(116);
        for (int x = -1; x <= 1; x++)
            scene.world().modifyBlockEntity(middle.east(x), ReactionVatBlockEntity.class, be -> {
                be.getFluidHandler().drain(1500, FluidAction.EXECUTE);
                be.getFluidHandler().fill(new FluidStack(Fluids.WATER, 1500), FluidAction.EXECUTE);
            });
        lesson.reveal(select.fromTo(middle.west(2), water.below(2)), Direction.UP);
        lesson.reveal(water.below());
        scene.world().setKineticSpeed(select.position(water.below()), 32);
        lesson.reveal(middle.east(2));
        lesson.item(water, Items.WATER_BUCKET);
        lesson.outline(select.fromTo(middle.west(2), water.below()), PonderPalette.GREEN, "return_water", 100);
        lesson.caption(6, water.below(), PonderPalette.GREEN, 112);
        scene.idle(122);

        var starter = util.grid().at(6, 3, 1);
        var gearing = hot.north().east();
        var crank = select.fromTo(starter, gearing.east());
        var loop = select.fromTo(2, 1, 2, 6, 3, 6).substract(select.position(scrubber.east()))
                .substract(crank).substract(select.position(gearing));
        scene.world().hideSection(loop, Direction.DOWN);
        scene.idle(16);
        lesson.reveal(scrubber.south());
        lesson.reveal(select.fromTo(scrubber, scrubber.east()), Direction.DOWN);
        scene.world().setKineticSpeed(select.fromTo(scrubber, scrubber.east()), 32);
        scene.effects().rotationSpeedIndicator(scrubber.east());
        lesson.caption(7, scrubber, PonderPalette.INPUT, 105);
        scene.idle(115);
        lesson.reveal(select.fromTo(scrubber.above(), scrubber.above(2)), Direction.DOWN);
        scene.world().setKineticSpeed(select.position(scrubber.above()), 32);
        tank(lesson, scrubber.above(2), ModFluids.VENT_GAS.getSource());
        lesson.item(scrubber.above(), ModFluids.VENT_GAS_BUCKET.get());
        lesson.outline(select.fromTo(scrubber, scrubber.above(2)), PonderPalette.INPUT, "gas_line", 95);
        lesson.caption(8, scrubber.above(2), PonderPalette.OUTPUT, 100);
        scene.idle(110);
        lesson.reveal(loop, Direction.UP);
        lesson.reveal(gearing);
        scene.world().setKineticSpeed(select.position(gearing), -32);
        lesson.reveal(crank, Direction.SOUTH);
        scene.world().setKineticSpeed(crank, 32);
        scene.effects().rotationDirectionIndicator(hot.north());
        lesson.caption(9, starter, PonderPalette.WHITE, 112);
        scene.idle(70);
        scene.world().hideSection(select.position(starter), Direction.NORTH);
        scene.effects().rotationSpeedIndicator(header.east());
        scene.idle(52);
        scene.markAsFinished();
    }

    private static void tank(PacerScene lesson, BlockPos pos, Fluid fluid) {
        lesson.scene.world().modifyBlockEntity(pos, FluidTankBlockEntity.class,
                be -> be.getTankInventory().fill(new FluidStack(fluid, 5000), FluidAction.EXECUTE));
    }
}
