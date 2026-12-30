package com.zet.modernindustry.client.ponder;

import com.zet.modernindustry.datagen.PacerStories;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;

/** Dedicated lesson covering Residue Sump Drain extraction, Helium-3 cracking, and Catalytic capsules. */
public final class PacerByproductsPonderScene {
    private PacerByproductsPonderScene() {}

    public static void program(SceneBuilder builder, SceneBuildingUtil util) {
        var lesson = new PacerScene(PacerStories.BYPRODUCTS, builder, util, 7, .91f, -1.15f);
        var scene = lesson.scene;
        var select = util.select();
        var sump = util.grid().at(3, 3, 2);
        var drain = select.fromTo(sump.below(2), sump);
        lesson.reveal(drain, Direction.UP);
        lesson.item(sump, ModItems.IRRADIATED_SALT.get());
        lesson.caption(1, drain, sump, PonderPalette.OUTPUT, 105);
        scene.idle(52);
        lesson.item(sump, ModItems.IRRADIATED_ASH.get());
        scene.idle(63);
        scene.world().hideSection(drain, Direction.DOWN);
        scene.idle(16);

        var gas = util.grid().at(1, 3, 4);
        var pump = gas.below();
        lesson.reveal(select.fromTo(gas.west(), gas.below(2)), Direction.WEST);
        scene.world().setKineticSpeed(select.fromTo(gas.west(), gas).add(select.position(pump)), 32);
        lesson.fillTank(gas.below(2), ModFluids.HELIUM_3.getSource());
        lesson.item(gas, ModFluids.HELIUM_3_BUCKET.get());
        lesson.caption(2, pump, PonderPalette.MEDIUM, 105);
        scene.idle(115);

        var spinner = gas.east(2);
        var cell = spinner.east(2);
        lesson.reveal(select.fromTo(spinner.below(2), spinner.east()), Direction.DOWN);
        scene.world().setKineticSpeed(select.fromTo(spinner, spinner.east()), 48);
        lesson.item(spinner, ModFluids.VENT_GAS_BUCKET.get());
        lesson.caption(3, spinner, PonderPalette.WHITE, 105);
        scene.idle(52);
        lesson.item(spinner, ModFluids.HELIUM_3_BUCKET.get());
        scene.idle(63);

        lesson.reveal(select.fromTo(cell.below(2), cell), Direction.DOWN);
        scene.world().setKineticSpeed(select.position(cell), 48);
        lesson.item(spinner, ModItems.IRRADIATED_SALT.get());
        lesson.item(cell, ModItems.IRRADIATED_ASH.get());
        lesson.caption(4, cell, PonderPalette.GREEN, 105);
        scene.idle(52);
        lesson.item(spinner, ModItems.FUSED_SALT_CRYSTAL.get());
        scene.idle(63);
        scene.world().setKineticSpeed(select.fromTo(gas.west(), cell).add(select.position(pump)), 0);

        var depot = util.grid().at(3, 1, 1);
        lesson.reveal(depot);
        scene.world().createItemOnBeltLike(depot, Direction.UP, ModItems.INCOMPLETE_CATALYTIC_CAPSULE.asStack());
        lesson.item(depot, ModItems.FUSED_SALT_CRYSTAL.get());
        lesson.caption(5, depot, PonderPalette.FAST, 120);
        scene.idle(50);
        scene.world().removeItemsFromBelt(depot);
        scene.world().createItemOnBeltLike(depot, Direction.UP, ModItems.CATALYTIC_FUSION_CAPSULE.asStack());
        lesson.item(depot, ModItems.CATALYTIC_FUSION_CAPSULE.get());
        scene.effects().indicateSuccess(depot);
        scene.idle(80);
        scene.markAsFinished();
    }
}
