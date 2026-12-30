package com.zet.modernindustry.datagen;

import com.zet.modernindustry.ModernIndustry;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.generators.ModelBuilder;
import net.neoforged.neoforge.client.model.generators.ModelFile;

/** Raised details share the 16-pixel projection of the face behind them.
 * Cull the whole relief against a neighboring cell, including the recessed parts. */
final class ThermalModels {
    private ThermalModels() {}

    static void catalyticCharge(ModBlockStateProvider provider) {
        var model = provider.models().getBuilder("pacer_charge_catalytic")
                .texture("body", ModernIndustry.asResource("block/catalytic_jacket"))
                .texture("particle", "#body");
        // Preserve the original rotor atlas. Each part uses the same side projection.
        for (int[] segment : new int[][]{{2, 4, 2}, {4, 6, 3}, {6, 10, 2}, {10, 12, 3}, {12, 14, 2}}) {
            int y = segment[0], top = segment[1], r = segment[2];
            var part = model.element().from(8 - r, y, 8 - r).to(8 + r, top, 8 + r);
            for (Direction side : Direction.values()) {
                var face = part.face(side).texture("#body");
                if (side.getAxis().isVertical()) face.uvs(5, 4, 11, 6);
                else face.uvs(8 - r, 16 - top, 8 + r, 16 - y);
                face.end();
            }
            part.end();
        }
    }

    static ModelFile indicator(ModBlockStateProvider provider, int heat) {
        var model = provider.models().getBuilder("casing_heat_" + heat)
                .texture("strip", ModernIndustry.asResource("block/casing_heat"))
                .texture("particle", "#strip");
        // Project one strip across the upper brass band. Leave the inspection glass clear.
        var band = model.element().from(-.02f, 14.5f, -.02f).to(16.02f, 16, 16.02f);
        for (Direction side : Direction.Plane.HORIZONTAL)
            band.face(side).uvs(0, 3 * heat, 16, 3 * heat + 3).texture("#strip")
                    .cullface(side).emissivity(heat == 0 ? 0 : 11, 0).end();
        band.end();
        return model;
    }

    static ModelFile build(ModBlockStateProvider provider, String name, boolean accumulator) {
        var model = provider.models().withExistingParent(name, ResourceLocation.withDefaultNamespace("block/block"));
        for (Direction side : Direction.values()) {
            String panel = switch (side) {
                case UP -> "top";
                case DOWN -> "bottom";
                case NORTH -> "front";
                case SOUTH -> accumulator ? "front" : "back";
                default -> "side";
            };
            model.texture(side.getName(), ModernIndustry.asResource("block/" + name + "_" + panel));
        }
        model.texture("particle", "#north");
        model.texture("edge", ModernIndustry.asResource("block/thermal_recess"));

        // Two forged end plates, a recessed vessel, and four full-height stanchions.
        part(model, null, 0, 0, 0, 16, 2, 16);
        part(model, null, 0, 14, 0, 16, 16, 16);
        part(model, null, 2, 2, 2, 14, 14, 14);
        for (int x : new int[]{0, 14})
            for (int z : new int[]{0, 14})
                part(model, null, x, 2, z, x + 2, 14, z + 2);

        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (accumulator) {
                // A stepped pressure jacket, held by two straps.
                relief(model, side, 3, 2, 13, 14, 1.35f, 2);
                relief(model, side, 5, 4, 11, 12, .8f, 1.35f);
                for (int y : new int[]{2, 12})
                    relief(model, side, 2, y, 14, y + 2, .4f, 1.35f);
                relief(model, side, 5, 5, 11, 11, 0, .8f);
            } else {
                // Copper returns are visible between the header and frame.
                for (int x : new int[]{2, 12})
                    relief(model, side, x, 2, x + 2, 14, .75f, 2);
                relief(model, side, 4, 3, 12, 13, 1, 2);
                // Stepped collar centered on the Create pipe axis.
                relief(model, side, 4, 6, 12, 10, 0, 1);
                relief(model, side, 6, 4, 10, 6, 0, 1);
                relief(model, side, 6, 10, 10, 12, 0, 1);
            }
        }
        return model;
    }

    private static void relief(ModelBuilder<?> model, Direction side, int left, int bottom, int right, int top,
            float near, float far) {
        switch (side) {
            case NORTH -> part(model, side, left, bottom, near, right, top, far);
            case SOUTH -> part(model, side, left, bottom, 16 - far, right, top, 16 - near);
            case WEST -> part(model, side, near, bottom, left, far, top, right);
            case EAST -> part(model, side, 16 - far, bottom, left, 16 - near, top, right);
            default -> throw new IllegalArgumentException("Expected a horizontal face");
        }
    }

    private static void part(ModelBuilder<?> model, Direction wall, float x, float y, float z,
            float x2, float y2, float z2) {
        var element = model.element().from(x, y, z).to(x2, y2, z2);
        for (Direction side : Direction.values()) {
            if (wall != null && side == wall.getOpposite()) continue;
            boolean exterior = switch (side) {
                case DOWN -> y == 0;
                case UP -> y2 == 16;
                case NORTH -> z == 0;
                case SOUTH -> z2 == 16;
                case WEST -> x == 0;
                case EAST -> x2 == 16;
            };
            if (wall == null && !exterior && side.getAxis().isVertical() && y > 0 && y2 < 16) continue;
            boolean projection = wall == null ? exterior || (x == 2 && z == 2) : side == wall;
            var face = element.face(side).texture(projection ? "#" + side.getName() : "#edge");
            if (wall != null || projection) face.cullface(wall == null ? side : wall);
            face.end();
        }
        element.end();
    }
}
