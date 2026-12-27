package com.zet.modernindustry.client.ponder;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.pipes.SmartFluidPipeBlockEntity;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.zet.modernindustry.power.FuelBurnerBlock;
import com.zet.modernindustry.power.FuelBurnerBlock.BurnerHeat;
import com.zet.modernindustry.power.IndustrialTurbineBlock;
import com.zet.modernindustry.power.IndustrialTurbineBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

public final class FuelBurnerPonderScene {
    private FuelBurnerPonderScene() {
    }

    public static void program(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("fuel_burner", "Making Steam with a Fuel Burner");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.world().showSection(util.select().layer(0), Direction.UP);
        BlockPos burner = util.grid().at(1, 1, 2);
        BlockPos basin = burner.above();
        BlockPos mixer = basin.above(2);
        BlockPos pipe = basin.east();
        BlockPos pump = pipe.east();
        BlockPos turbine = pump.east();
        scene.world().setBlock(burner, ModBlocks.FUEL_BURNER.get().defaultBlockState()
                .setValue(FuelBurnerBlock.HEAT_LEVEL, BurnerHeat.KINDLED.createHeat()), false);
        scene.world().showSection(util.select().position(burner), Direction.DOWN);
        scene.idle(12);
        scene.overlay().showControls(util.vector().topOf(burner), Pointing.DOWN, 40)
                .withItem(new ItemStack(ModFluids.SYNTHETIC_FUEL.get().getBucket()));
        scene.overlay().showText(85).attachKeyFrame().colored(PonderPalette.INPUT)
                .text("Feed Synthetic Fuel to the burner for heat. Add Oxygen for superheating.")
                .pointAt(util.vector().centerOf(burner));
        scene.idle(95);

        scene.world().setBlock(basin, AllBlocks.BASIN.get().defaultBlockState(), false);
        scene.world().modifyBlockEntity(basin, BasinBlockEntity.class, be -> {
            be.getFilter().setFilter(new ItemStack(ModFluids.STEAM_BUCKET.get()));
            be.getTanks().getFirst().getPrimaryHandler().fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE);
        });
        scene.world().setBlock(mixer, AllBlocks.MECHANICAL_MIXER.get().defaultBlockState(), false);
        scene.world().showSection(util.select().position(basin), Direction.DOWN);
        scene.idle(8);
        scene.world().showSection(util.select().position(mixer), Direction.DOWN);
        scene.world().setKineticSpeed(util.select().position(mixer), 64);
        scene.idle(10);
        scene.overlay().showText(90).attachKeyFrame()
                .text("Run a Mixer two blocks above the Basin. One bucket of Water keeps two 500 mB batches circulating.")
                .pointAt(util.vector().centerOf(basin));
        scene.idle(100);

        scene.world().setBlock(pipe, AllBlocks.SMART_FLUID_PIPE.get().defaultBlockState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST), false);
        scene.world().setFilterData(util.select().position(pipe), SmartFluidPipeBlockEntity.class,
                new ItemStack(ModFluids.STEAM_BUCKET.get()));
        scene.world().setBlock(pump, AllBlocks.MECHANICAL_PUMP.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.EAST), false);
        scene.world().setBlock(turbine, ModBlocks.INDUSTRIAL_TURBINE.get().defaultBlockState()
                .setValue(IndustrialTurbineBlock.FACING, Direction.NORTH), false);
        scene.world().showSection(util.select().fromTo(pipe, turbine), Direction.WEST);
        scene.world().setKineticSpeed(util.select().position(pump), 64);
        scene.idle(12);
        scene.overlay().showControls(util.vector().topOf(pipe), Pointing.DOWN, 45)
                .withItem(new ItemStack(ModFluids.STEAM_BUCKET.get()));
        scene.overlay().showText(95).attachKeyFrame().colored(PonderPalette.OUTPUT)
                .text("Set the Smart Fluid Pipe to Steam so the pump leaves the Water in the Basin.")
                .pointAt(util.vector().centerOf(pipe));
        scene.idle(105);
        scene.world().modifyBlockEntityNBT(util.select().position(turbine), IndustrialTurbineBlockEntity.class,
                tag -> tag.putString("Status", IndustrialTurbineBlockEntity.Status.RUNNING.name()));
        scene.world().setKineticSpeed(util.select().position(turbine), 32);
        scene.effects().rotationSpeedIndicator(turbine);
        scene.overlay().showText(100).attachKeyFrame().colored(PonderPalette.BLUE)
                .text("Pump Spent Steam to a fan-cooled Reaction Vat. Filter the return pipe for Water and send it back to this Basin.")
                .pointAt(util.vector().centerOf(turbine));
        scene.idle(110);
        scene.markAsFinished();
    }
}
