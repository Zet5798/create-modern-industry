package com.zet.modernindustry.client.ponder;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity.Phase;
import com.simibubi.create.content.logistics.chute.ChuteBlockEntity;
import com.zet.modernindustry.datagen.PacerStories;
import com.zet.modernindustry.power.pacer.PacerConsoleBlockEntity;
import com.zet.modernindustry.power.pacer.PacerConsoleBlockEntity.Mode;
import com.zet.modernindustry.power.pacer.PacerPartBlock;
import com.zet.modernindustry.power.pacer.PacerPortBlockEntity;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.PacerBlocks;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class PacerCavityPonderScene {
    private PacerCavityPonderScene() {}

    public static void program(SceneBuilder builder, SceneBuildingUtil util) {
        var lesson = new PacerScene(PacerStories.CAVITY, builder, util, 9, .51f, -2.95f);
        var scene = lesson.scene;
        var grid = util.grid();
        var select = util.select();
        var valve = grid.at(4, 1, 4);
        var sump = valve.above();
        var center = grid.at(4, 5, 4);
        var breech = grid.at(4, 8, 4);
        var chute = breech.above();
        var arm = chute.west(2);
        var depot = arm.north(2);
        var cog = arm.south();
        var drive = select.fromTo(cog, cog.above());
        var loader = select.position(depot).add(select.position(arm)).add(select.position(chute))
                .add(select.fromTo(cog, cog.above()));
        var console = grid.at(2, 4, 1);
        var east = grid.at(7, 7, 4);
        var south = grid.at(4, 7, 7);
        var nozzles = select.position(east).add(select.position(south));
        var roof = select.fromTo(1, 8, 1, 7, 8, 7).substract(select.position(breech));
        var front = select.fromTo(1, 3, 1, 7, 7, 1).add(select.fromTo(1, 3, 2, 1, 7, 7));
        var rear = select.fromTo(7, 3, 2, 7, 7, 7).add(select.fromTo(2, 3, 7, 6, 7, 7))
                .substract(nozzles);
        var backing = select.fromTo(2, 9, 2, 6, 9, 6).substract(loader)
                .add(select.fromTo(2, 1, 2, 6, 1, 6).substract(select.position(valve)))
                .add(select.fromTo(8, 3, 2, 8, 7, 6).substract(select.position(east.east())))
                .add(select.fromTo(2, 3, 8, 6, 7, 8).substract(select.position(south.south())));

        lesson.reveal(valve);
        scene.world().modifyBlockEntity(valve, PacerPortBlockEntity.class, be -> be.previewValve(false));
        lesson.reveal(sump);
        lesson.caption(1, valve, PonderPalette.OUTPUT, 92);
        scene.idle(100);
        lesson.reveal(select.fromTo(1, 2, 1, 7, 2, 7).substract(select.position(sump)), Direction.UP);
        lesson.reveal(rear, Direction.DOWN);
        lesson.caption(2, center, PonderPalette.WHITE, 92);
        scene.idle(100);
        lesson.reveal(nozzles, Direction.DOWN);
        lesson.item(east, ModFluids.MOLTEN_SALT.get().getBucket());
        lesson.caption(3, south, PonderPalette.INPUT, 105);
        scene.idle(114);

        lesson.reveal(roof, Direction.DOWN);
        lesson.reveal(breech);
        lesson.item(breech, ModItems.STANDARD_PULSE_CHARGE.get());
        lesson.caption(4, breech, PonderPalette.INPUT, 82);
        scene.idle(90);
        lesson.reveal(front, Direction.DOWN);
        scene.world().modifyBlocks(select.fromTo(1, 2, 1, 7, 8, 7), s -> s.hasProperty(PacerPartBlock.ASSEMBLED)
                ? s.setValue(PacerPartBlock.ASSEMBLED, true) : s, false);
        scene.world().modifyBlockEntityNBT(select.position(console), PacerConsoleBlockEntity.class, tag -> {
            tag.putLong("Min", grid.at(1, 2, 1).asLong());
            tag.putLong("Max", grid.at(7, 8, 7).asLong());
            tag.putBoolean("Formed", true);
            tag.putString("Phase", "IDLE");
        });
        scene.effects().indicateSuccess(console);
        lesson.caption(5, console, PonderPalette.GREEN, 108);
        scene.idle(116);
        lesson.reveal(backing, Direction.DOWN);
        lesson.item(breech.west(), PacerBlocks.ROCK_SALT.get());
        lesson.caption(6, breech.west().above(), PonderPalette.WHITE, 116);
        scene.idle(124);
        scene.world().hideSection(backing, Direction.UP);
        scene.idle(16);

        // Use the two native arm targets in the template. At 64 RPM each leg takes 16 ticks.
        lesson.reveal(chute);
        lesson.reveal(depot);
        var charge = new ItemStack(ModItems.STANDARD_PULSE_CHARGE.get());
        scene.world().createItemOnBeltLike(depot, Direction.UP, charge.copy());
        lesson.reveal(arm);
        lesson.reveal(drive, Direction.DOWN);
        scene.world().setKineticSpeed(drive, -64);
        scene.world().setKineticSpeed(select.position(arm), 64);
        scene.effects().rotationSpeedIndicator(cog);
        lesson.caption(7, depot, PonderPalette.INPUT, 122);
        scene.idle(17);
        scene.world().instructArm(arm, Phase.MOVE_TO_INPUT, ItemStack.EMPTY, 0);
        scene.idle(18);
        scene.world().removeItemsFromBelt(depot);
        scene.world().instructArm(arm, Phase.SEARCH_OUTPUTS, charge, -1);
        scene.idle(18);
        scene.world().instructArm(arm, Phase.MOVE_TO_OUTPUT, charge, 0);
        scene.idle(18);
        scene.world().instructArm(arm, Phase.SEARCH_INPUTS, ItemStack.EMPTY, -1);
        scene.world().modifyBlockEntity(chute, ChuteBlockEntity.class, be -> be.setItem(charge.copy(), 1));
        scene.idle(12);
        scene.world().modifyBlockEntity(chute, ChuteBlockEntity.class, be -> be.setItem(ItemStack.EMPTY));
        scene.effects().indicateSuccess(chute);
        scene.idle(47);

        // Cycle the actual bezel on the Console, ending in standby for the empty-hand gesture.
        lesson.caption(8, console, PonderPalette.WHITE, 110);
        for (Mode mode : new Mode[] {Mode.ASSISTED, Mode.MANUAL_CREATE, Mode.STANDBY}) {
            scene.overlay().showControls(util.vector().topOf(console), Pointing.DOWN, 28)
                    .rightClick().withItem(AllItems.WRENCH.asStack());
            scene.world().modifyBlockEntityNBT(select.position(console), PacerConsoleBlockEntity.class, tag -> {
                tag.putBoolean("Auto", mode == Mode.ASSISTED);
                tag.putBoolean("Manual", mode == Mode.MANUAL_CREATE);
            });
            scene.idle(40);
        }
        scene.overlay().showControls(util.vector().topOf(console), Pointing.DOWN, 42).rightClick();
        scene.world().modifyBlockEntityNBT(select.position(console), PacerConsoleBlockEntity.class,
                tag -> tag.putBoolean("Auto", true));
        lesson.caption(9, console, PonderPalette.GREEN, 99);
        scene.idle(110);
        // Reveal a cross section without changing any blocks inside the shell.
        scene.world().hideSection(loader, Direction.UP);
        scene.world().hideSection(front, Direction.NORTH);
        scene.world().hideSection(roof, Direction.UP);
        scene.idle(20);
        lesson.caption(10, breech, PonderPalette.WHITE, 120);
        scene.idle(18);
        for (int i = -1; i <= 1; i++) {
            scene.effects().emitParticles(util.vector().centerOf(east.west()),
                    scene.effects().simpleParticleEmitter(ParticleTypes.FLAME, new Vec3(-.09, -.12, .035 * i)), .5f, 35);
            scene.effects().emitParticles(util.vector().centerOf(south.north()),
                    scene.effects().simpleParticleEmitter(ParticleTypes.FLAME, new Vec3(.035 * i, -.12, -.09)), .5f, 35);
        }
        scene.idle(20);
        scene.world().modifyBlockEntity(valve, PacerPortBlockEntity.class, be -> be.previewValve(true));
        scene.idle(10);
        // Slow the descent for the cutaway. The same renderer supplies both
        // shutters and the falling charge in the world and in Ponder.
        for (int tick = 0; tick <= 36; tick++) {
            float t = tick / 36f;
            scene.world().modifyBlockEntity(breech, PacerPortBlockEntity.class, be -> be.previewDrop(t, 3, false));
            scene.idle(1);
        }
        scene.world().modifyBlockEntity(breech, PacerPortBlockEntity.class, be -> be.previewDrop(-1, 0, false));
        for (int i = 0; i < 16; i++) {
            double angle = i * Math.PI / 8;
            scene.effects().emitParticles(util.vector().centerOf(center),
                    scene.effects().simpleParticleEmitter(ParticleTypes.CRIT,
                            new Vec3(.4 * Math.cos(angle), .05, .4 * Math.sin(angle))), 1, 2);
        }
        scene.idle(45);
        scene.world().modifyBlockEntity(valve, PacerPortBlockEntity.class, be -> be.previewValve(false));
        lesson.item(sump, ModFluids.SUPERHEATED_MOLTEN_SALT.get().getBucket());
        lesson.caption(11, valve, PonderPalette.OUTPUT, 90);
        scene.idle(98);
        scene.world().modifyBlockEntityNBT(select.position(console), PacerConsoleBlockEntity.class,
                tag -> tag.putBoolean("Auto", false));
        lesson.reveal(front, Direction.SOUTH);
        lesson.reveal(roof, Direction.DOWN);
        lesson.reveal(loader, Direction.DOWN);
        lesson.caption(12, console, PonderPalette.RED, 110);
        scene.idle(120);
        scene.markAsFinished();
    }
}
