package com.zet.modernindustry.client.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.zet.modernindustry.power.FuelEngineBlock;
import com.zet.modernindustry.power.FuelEngineBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

public final class FuelEnginePonderScene {

    private FuelEnginePonderScene() {
    }

    public static void program(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("fuel_engine", "Compact Fuel Engine");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos enginePos = util.grid().at(2, 1, 2);
        scene.world().setBlock(enginePos, ModBlocks.FUEL_ENGINE.get().defaultBlockState()
                .setValue(FuelEngineBlock.FACING, Direction.NORTH), false);
        scene.world().showSection(util.select().position(enginePos), Direction.DOWN);
        scene.idle(12);

        scene.overlay().showText(75)
                .attachKeyFrame()
                .text("The Fuel Engine is a simple, standalone kinetic generator for machines and outposts")
                .pointAt(util.vector().centerOf(enginePos))
                .placeNearTarget();
        scene.idle(85);

        scene.world().modifyBlockEntity(enginePos, FuelEngineBlockEntity.class,
                be -> be.getTank().fill(
                        new FluidStack((Fluid) ModFluids.SYNTHETIC_FUEL.getSource(), 1000), FluidAction.EXECUTE));
        scene.world().modifyBlockEntityNBT(util.select().position(enginePos), FuelEngineBlockEntity.class,
                tag -> tag.putString("Mode", FuelEngineBlockEntity.FuelMode.SYNTHETIC.name()));
        scene.world().setKineticSpeed(util.select().position(enginePos), 32);
        scene.effects().rotationSpeedIndicator(enginePos);
        scene.overlay().showControls(util.vector().topOf(enginePos), Pointing.DOWN, 40)
                .withItem(new ItemStack(com.zet.modernindustry.registry.ModItems.FUEL_CANISTER.get()));
        scene.overlay().showText(85)
                .attachKeyFrame()
                .colored(PonderPalette.OUTPUT)
                .text("Right-click with a Synthetic Fuel Bucket or Fuel Canister (or pipe it in) for 1024 SU at 32 RPM — 200s per bucket")
                .pointAt(util.vector().centerOf(enginePos))
                .placeNearTarget();
        scene.idle(95);

        scene.world().modifyBlockEntity(enginePos, FuelEngineBlockEntity.class, be -> {
            be.getTank().drain(1000, FluidAction.EXECUTE);
            be.getTank().fill(new FluidStack((Fluid) ModFluids.HYDROGEN.getSource(), 1000), FluidAction.EXECUTE);
        });
        scene.world().modifyBlockEntityNBT(util.select().position(enginePos), FuelEngineBlockEntity.class,
                tag -> tag.putString("Mode", FuelEngineBlockEntity.FuelMode.HYDROGEN.name()));
        scene.world().setKineticSpeed(util.select().position(enginePos), 16);
        scene.overlay().showText(85)
                .attachKeyFrame()
                .colored(PonderPalette.BLUE)
                .text("Hydrogen gas also works as an emergency buffer fuel (256 SU at 16 RPM), draining rapidly")
                .pointAt(util.vector().centerOf(enginePos))
                .placeNearTarget();
        scene.idle(95);

        scene.overlay().showText(70)
                .attachKeyFrame()
                .text("Use the front shaft and rear fuel pipe. Ponder an Engine Cylinder to expand the four free sides.")
                .pointAt(util.vector().centerOf(enginePos))
                .placeNearTarget();
        scene.idle(80);

        scene.world().setKineticSpeed(util.select().position(enginePos), 0);
        scene.markAsFinished();
    }
}
