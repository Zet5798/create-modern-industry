package com.zet.modernindustry.client.ponder;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

public final class IndustrialTurbinePonderScene {

    private IndustrialTurbinePonderScene() {
    }

    public static void program(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("industrial_turbine", "Realistic Steam Power Plant");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos tank = util.grid().at(2, 2, 2);
        BlockPos burner = tank.below();
        BlockPos whistle = tank.above();
        BlockPos feedPump = tank.west();
        BlockPos reservoir = feedPump.west();
        BlockPos turbine = tank.north();
        BlockPos exhaustPump = turbine.east();
        BlockPos vat = exhaustPump.east();
        BlockPos fan = vat.south();
        BlockPos lamp = turbine.west();

        scene.world().setBlock(burner, ModBlocks.FUEL_BURNER.get().defaultBlockState()
                .setValue(FuelBurnerBlock.HEAT_LEVEL, BurnerHeat.KINDLED.createHeat()), false);
        var tankState = AllBlocks.FLUID_TANK.get().defaultBlockState();
        for (int x = 0; x < 2; x++)
            for (int z = 0; z < 2; z++)
                scene.world().setBlock(tank.offset(x, 0, z), tankState, false);
        scene.world().showSection(util.select().position(burner), Direction.DOWN);
        scene.idle(8);
        scene.world().showSection(util.select().fromTo(tank, tank.east().south()), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showControls(util.vector().centerOf(burner), Pointing.RIGHT, 40)
                .withItem(new ItemStack(ModFluids.SYNTHETIC_FUEL.get().getBucket()));
        scene.overlay().showText(85)
                .attachKeyFrame()
                .colored(PonderPalette.INPUT)
                .text("Heat four connected Fluid Tanks with a Fuel Burner running on Synthetic Fuel.")
                .pointAt(util.vector().centerOf(burner));
        scene.idle(95);

        var pump = AllBlocks.MECHANICAL_PUMP.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.EAST);
        scene.world().setBlock(whistle, AllBlocks.STEAM_WHISTLE.get().defaultBlockState(), false);
        scene.world().showSection(util.select().position(whistle), Direction.DOWN);
        scene.idle(10);
        scene.world().setBlock(reservoir, tankState, false);
        scene.world().modifyBlockEntity(reservoir, FluidTankBlockEntity.class,
                be -> be.getTankInventory().fill(new FluidStack(Fluids.WATER, 8000), FluidAction.EXECUTE));
        scene.world().setBlock(feedPump, pump, false);
        scene.world().showSection(util.select().fromTo(reservoir, feedPump), Direction.EAST);
        scene.world().setKineticSpeed(util.select().position(feedPump), 64);
        scene.overlay().showControls(util.vector().topOf(reservoir), Pointing.DOWN, 40)
                .withItem(new ItemStack(Items.WATER_BUCKET));
        scene.overlay().showText(90)
                .attachKeyFrame()
                .colored(PonderPalette.INPUT)
                .text("Fit a Steam Whistle and pump Water continuously. Each boiler level needs 10 mB per tick.")
                .pointAt(util.vector().centerOf(whistle));
        scene.idle(100);

        scene.world().setBlock(turbine, ModBlocks.INDUSTRIAL_TURBINE.get().defaultBlockState()
                .setValue(IndustrialTurbineBlock.FACING, Direction.NORTH), false);
        scene.world().showSection(util.select().position(turbine), Direction.SOUTH);
        scene.world().modifyBlockEntityNBT(util.select().position(turbine), IndustrialTurbineBlockEntity.class,
                tag -> tag.putString("Status", IndustrialTurbineBlockEntity.Status.RUNNING.name()));
        scene.world().setKineticSpeed(util.select().position(turbine), 32);
        scene.effects().rotationSpeedIndicator(turbine);
        scene.overlay().showText(115)
                .attachKeyFrame()
                .text("Mount the turbine facing out. Turbines share spare heat after Steam Engines. You can also pipe Steam directly into a non-shaft face.")
                .pointAt(util.vector().centerOf(turbine));
        scene.idle(125);

        scene.world().setBlock(exhaustPump, pump, false);
        scene.world().setBlock(vat, ModBlocks.REACTION_VAT.get().defaultBlockState(), false);
        scene.world().setBlock(fan, AllBlocks.ENCASED_FAN.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.NORTH), false);
        scene.world().showSection(util.select().fromTo(exhaustPump, vat).add(util.select().position(fan)), Direction.WEST);
        scene.world().setKineticSpeed(util.select().position(exhaustPump), 32);
        scene.world().setKineticSpeed(util.select().position(fan), -32);
        scene.overlay().showControls(util.vector().topOf(exhaustPump), Pointing.DOWN, 40)
                .withItem(new ItemStack(ModFluids.SPENT_STEAM_BUCKET.get()));
        scene.overlay().showText(100)
                .attachKeyFrame()
                .colored(PonderPalette.BLUE)
                .text("A fan-cooled vat turns Spent Steam into Water. Keep exhaust below three quarters full for 25 percent more SU.")
                .pointAt(util.vector().centerOf(vat));
        scene.idle(110);

        scene.world().setBlock(lamp, Blocks.REDSTONE_LAMP.defaultBlockState()
                .setValue(RedstoneLampBlock.LIT, true), false);
        // Show closed condensate water return pipe heading from the Reaction Vat back to the reservoir.
        var retEast = vat.north();
        var retCorner = retEast.west(4);
        var retLink = reservoir.north();
        var pipeBase = AllBlocks.FLUID_PIPE.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.PipeBlock.NORTH, false)
                .setValue(net.minecraft.world.level.block.PipeBlock.SOUTH, false)
                .setValue(net.minecraft.world.level.block.PipeBlock.EAST, false)
                .setValue(net.minecraft.world.level.block.PipeBlock.WEST, false)
                .setValue(net.minecraft.world.level.block.PipeBlock.UP, false)
                .setValue(net.minecraft.world.level.block.PipeBlock.DOWN, false);
        scene.world().setBlock(retEast, pipeBase
                .setValue(net.minecraft.world.level.block.PipeBlock.SOUTH, true)
                .setValue(net.minecraft.world.level.block.PipeBlock.WEST, true), false);
        for (int i = 1; i <= 3; i++)
            scene.world().setBlock(retEast.west(i), pipeBase
                    .setValue(net.minecraft.world.level.block.PipeBlock.EAST, true)
                    .setValue(net.minecraft.world.level.block.PipeBlock.WEST, true), false);
        scene.world().setBlock(retCorner, pipeBase
                .setValue(net.minecraft.world.level.block.PipeBlock.EAST, true)
                .setValue(net.minecraft.world.level.block.PipeBlock.SOUTH, true), false);
        scene.world().setBlock(retLink, pipeBase
                .setValue(net.minecraft.world.level.block.PipeBlock.NORTH, true)
                .setValue(net.minecraft.world.level.block.PipeBlock.SOUTH, true), false);
        var returnPipe = util.select().fromTo(retCorner, retEast).add(util.select().position(retLink));
        scene.world().showSection(returnPipe.add(util.select().position(lamp)), Direction.SOUTH);
        scene.overlay().showOutline(PonderPalette.GREEN, "closed_loop", returnPipe, 85);
        scene.overlay().showText(90)
                .attachKeyFrame()
                .colored(PonderPalette.GREEN)
                .text("Return condensed Water to the boiler tank to close the loop. Use Display Links and comparators to monitor.")
                .pointAt(util.vector().centerOf(retEast.west(2)));
        scene.idle(100);

        scene.world().setKineticSpeed(util.select().position(fan).add(util.select().position(turbine))
                .add(util.select().position(feedPump)).add(util.select().position(exhaustPump)), 0);
        scene.markAsFinished();
    }
}
