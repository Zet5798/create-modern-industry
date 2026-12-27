package com.zet.modernindustry.client.ponder;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.zet.modernindustry.power.ReactionVatBlock;
import com.zet.modernindustry.power.ReactionVatBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;

import java.util.List;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

public final class ReactionVatPonderScene {

    private ReactionVatPonderScene() {
    }

    public static void program(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("reaction_vat", "Open-Topped Reaction Vat Pool");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos vat1 = util.grid().at(1, 1, 1);
        BlockPos vat2 = util.grid().at(2, 1, 1);
        BlockPos vat3 = util.grid().at(1, 1, 2);
        BlockPos vat4 = util.grid().at(2, 1, 2);
        BlockPos snowPos = util.grid().at(3, 1, 1);
        BlockPos fanPos = util.grid().at(4, 1, 1);

        var poolSel = util.select().fromTo(vat1, vat4);
        // A Ponder level does not run the server-side pool merge or spread its fluid.
        var pool = List.of(vat1, vat2, vat3, vat4);
        for (BlockPos pos : pool) {
            var state = ModBlocks.REACTION_VAT.get().defaultBlockState();
            for (Direction side : Direction.Plane.HORIZONTAL)
                if (pool.contains(pos.relative(side)))
                    state = state.setValue(ReactionVatBlock.wallProperty(side), false);
            scene.world().setBlock(pos, state, false);
        }

        scene.world().showSection(poolSel, Direction.DOWN);
        scene.idle(12);
        scene.overlay().showText(80)
                .attachKeyFrame()
                .text("Reaction Vats connect horizontally into open pools of any size — 1x1, 2x2, 3x3 and more")
                .pointAt(util.vector().centerOf(vat2))
                .placeNearTarget();
        scene.idle(90);

        for (BlockPos pos : pool)
            scene.world().modifyBlockEntity(pos, ReactionVatBlockEntity.class,
                    be -> be.getFluidHandler().fill(ReactionVatBlockEntity.volatileStack(2000), FluidAction.EXECUTE));
        scene.overlay().showControls(util.vector().topOf(vat2), Pointing.DOWN, 40)
                .withItem(new ItemStack(ModFluids.VOLATILE_ELECTROLYTE.get().getBucket()));
        scene.overlay().showText(85)
                .attachKeyFrame()
                .colored(PonderPalette.INPUT)
                .text("Pipe or bucket hot Volatile Electrolyte (from a heated Basin mixing Caustic, Hydrogen and Coal) into the pool")
                .pointAt(util.vector().centerOf(vat1))
                .placeNearTarget();
        scene.idle(95);

        scene.world().setBlock(snowPos, Blocks.SNOW_BLOCK.defaultBlockState(), false);
        scene.world().setBlock(fanPos, AllBlocks.ENCASED_FAN.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST), false);
        scene.world().setKineticSpeed(util.select().position(fanPos), 32);
        scene.world().showSection(util.select().position(snowPos).add(util.select().position(fanPos)), Direction.WEST);
        scene.effects().emitParticles(util.vector().topOf(vat2),
                scene.effects().simpleParticleEmitter(ParticleTypes.SNOWFLAKE, new Vec3(-0.04, 0.03, 0)), 2, 40);
        scene.overlay().showText(85)
                .attachKeyFrame()
                .colored(PonderPalette.BLUE)
                .text("Blow an Encased Fan across the pool; adding Snow or Ice chills the air 2x-3x faster")
                .pointAt(util.vector().centerOf(snowPos))
                .placeNearTarget();
        scene.idle(95);

        for (BlockPos pos : pool) {
            scene.world().modifyBlockEntity(pos, ReactionVatBlockEntity.class, be -> {
                be.getFluidHandler().drain(ReactionVatBlockEntity.volatileStack(2000), FluidAction.EXECUTE);
                be.getFluidHandler().fill(ReactionVatBlockEntity.syntheticStack(2000), FluidAction.EXECUTE);
            });
        }
        scene.overlay().showText(80)
                .attachKeyFrame()
                .colored(PonderPalette.OUTPUT)
                .text("Condenses Volatile Electrolyte into Synthetic Fuel — or condenses Spent Steam into Water for the boiler")
                .pointAt(util.vector().centerOf(vat4))
                .placeNearTarget();
        scene.idle(90);

        scene.world().setKineticSpeed(util.select().position(fanPos), 0);
        scene.markAsFinished();
    }
}
