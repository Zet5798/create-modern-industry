package com.zet.modernindustry.client.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.zet.modernindustry.power.FuelEngineBlockEntity;
import com.zet.modernindustry.power.ReactionVatBlockEntity;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

public final class EngineCylinderPonderScene {
    private EngineCylinderPonderScene() {
    }

    private static void connect(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos hub, Direction side) {
        scene.world().showSection(util.select().position(hub.relative(side)), side.getOpposite());
        scene.idle(12);
        scene.world().modifyBlockEntityNBT(util.select().position(hub), FuelEngineBlockEntity.class,
                tag -> tag.putInt("Cylinders", tag.getInt("Cylinders") | FuelEngineBlockEntity.bit(side)));
    }

    public static void program(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("engine_cylinder", "Building a Radial Fuel Engine");
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(1.40f);
        scene.showBasePlate();
        BlockPos hub = util.grid().at(2, 2, 2);
        BlockPos fan = hub.east(2);
        var drive = util.select().fromTo(hub, hub.north());
        scene.world().showSection(drive, Direction.DOWN);
        scene.idle(15);
        scene.world().modifyBlockEntity(hub, FuelEngineBlockEntity.class,
                be -> be.getTank().fill(ReactionVatBlockEntity.syntheticStack(1000), FluidAction.EXECUTE));
        scene.world().modifyBlockEntityNBT(util.select().position(hub), FuelEngineBlockEntity.class,
                tag -> tag.putString("Mode", "SYNTHETIC"));
        scene.world().setKineticSpeed(drive, 32);
        scene.effects().rotationSpeedIndicator(hub.north());
        scene.overlay().showText(85).attachKeyFrame()
                .text("Start with a Fuel Engine. Pipe Synthetic Fuel into the back and take rotation from the front.")
                .pointAt(util.vector().centerOf(hub.north()));
        scene.idle(95);

        connect(scene, util, hub, Direction.WEST);
        scene.overlay().showText(90).attachKeyFrame()
                .text("Place a Cylinder against the crankcase with its vent facing out. Each adds 1024 SU and burns 1 mB per 4 ticks.")
                .pointAt(util.vector().centerOf(hub.west()));
        scene.idle(100);

        connect(scene, util, hub, Direction.EAST);
        scene.overlay().showText(80).attachKeyFrame().colored(PonderPalette.OUTPUT)
                .text("Match it on the opposite side for a 512 SU balance bonus. This pair delivers 3584 SU at 32 RPM.")
                .pointAt(util.vector().centerOf(hub));
        scene.idle(90);

        connect(scene, util, hub, Direction.UP);
        connect(scene, util, hub, Direction.DOWN);
        scene.overlay().showText(85).attachKeyFrame()
                .text("Two balanced pairs give 6144 SU. A full bucket lasts 40 seconds. Hydrogen bypasses the cylinders.")
                .pointAt(util.vector().centerOf(hub.above()));
        scene.idle(95);

        scene.world().showSection(util.select().position(fan), Direction.WEST);
        scene.world().setKineticSpeed(util.select().position(fan), -32);
        scene.idle(15);
        scene.world().modifyBlockEntityNBT(util.select().position(hub), FuelEngineBlockEntity.class,
                tag -> tag.putInt("Intakes", FuelEngineBlockEntity.bit(Direction.EAST)));
        scene.overlay().showText(105).attachKeyFrame().colored(PonderPalette.OUTPUT)
                .text("Blow an Encased Fan straight into a vent at 32 RPM or faster. Each adds 512 SU. Feed all four for 8192 SU.")
                .pointAt(util.vector().centerOf(fan));
        scene.idle(115);
        scene.markAsFinished();
    }
}
