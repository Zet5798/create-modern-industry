package com.zet.modernindustry.gametest;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.imageio.ImageIO;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.machine.IndustrialMachineBlock;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModCreativeTabs;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public class Phase8GameTests {

    private static final String MODID = ModernIndustry.MODID;

    private static final List<String> MACHINES = List.of(
            "hydraulic_press", "electrolyzer", "electrorefining_cell", "centrifuge", "precision_assembler");

    private static final List<String> MACHINE_PARTIALS = List.of(
            "shaft_stub", "vertical_piston_shaft", "hoist_chain",
            "hydraulic_press_head", "electrolyzer_electrodes", "electrolyzer_bubbles",
            "electrorefining_cell_electrodes", "centrifuge_drum", "precision_assembler_arm",
            "precision_assembler_screw", "precision_assembler_spindle", "precision_assembler_jaw",
            "precision_assembler_jig", "engine_mount", "engine_piston", "turbine_rotor", "fuel_engine_flywheel",
            "status_bezel_off", "status_bezel_green", "status_bezel_amber", "status_bezel_blue");

    private static byte[] readResource(String path) {
        try {
            Path file = ModList.get().getModFileById(MODID).getFile().findResource(path.split("/"));
            if (file != null && Files.exists(file))
                return Files.readAllBytes(file);
        } catch (RuntimeException | IOException ignored) {
        }
        String classpath = path.startsWith("/") ? path.substring(1) : path;
        try (InputStream in = Phase8GameTests.class.getClassLoader().getResourceAsStream(classpath)) {
            if (in != null)
                return in.readAllBytes();
        } catch (IOException ignored) {
        }
        throw new AssertionError("Missing resource " + path);
    }

    private static JsonObject parseJson(String path) {
        String text = new String(readResource(path), StandardCharsets.UTF_8);
        JsonElement element = JsonParser.parseString(text);
        if (!element.isJsonObject())
            throw new AssertionError("Expected JSON object in " + path);
        return element.getAsJsonObject();
    }

    private static void validateModel(String ref, Set<String> seen) {
        ResourceLocation rl = ResourceLocation.tryParse(ref);
        if (rl == null)
            throw new AssertionError("Invalid model reference: " + ref);
        if (!rl.getNamespace().equals(MODID))
            return;
        String path = "assets/modernindustry/models/" + rl.getPath() + ".json";
        if (!seen.add(path))
            return;
        JsonObject json = parseJson(path);
        if (json.has("parent"))
            validateModel(json.get("parent").getAsString(), seen);
        if (json.has("textures")) {
            JsonObject textures = json.getAsJsonObject("textures");
            for (Map.Entry<String, JsonElement> entry : textures.entrySet()) {
                String value = entry.getValue().getAsString();
                if (value.startsWith("#"))
                    continue;
                ResourceLocation tex = ResourceLocation.tryParse(value);
                if (tex == null)
                    throw new AssertionError("Invalid texture reference " + value + " in " + path);
                if (tex.getNamespace().equals(MODID))
                    readResource("assets/modernindustry/textures/" + tex.getPath() + ".png");
            }
            if (json.has("elements")) {
                for (JsonElement element : json.getAsJsonArray("elements")) {
                    JsonObject faces = element.getAsJsonObject().getAsJsonObject("faces");
                    if (faces == null)
                        continue;
                    for (Map.Entry<String, JsonElement> face : faces.entrySet()) {
                        String texRef = face.getValue().getAsJsonObject().get("texture").getAsString();
                        if (!texRef.startsWith("#"))
                            throw new AssertionError("Face texture must use #key in " + path + ": " + texRef);
                        if (!textures.has(texRef.substring(1)))
                            throw new AssertionError("Unresolved texture key " + texRef + " in " + path);
                    }
                }
            }
        }
    }

    private static void validateBlockstate(Block block, Set<String> seenModels) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        String path = "assets/modernindustry/blockstates/" + id.getPath() + ".json";
        JsonObject json = parseJson(path);
        int refs = 0;
        if (json.has("variants")) {
            for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("variants").entrySet()) {
                JsonElement v = entry.getValue();
                List<JsonElement> entries = new ArrayList<>();
                if (v.isJsonArray()) v.getAsJsonArray().forEach(entries::add); else entries.add(v);
                for (JsonElement variant : entries) {
                    validateModel(variant.getAsJsonObject().get("model").getAsString(), seenModels);
                    refs++;
                }
            }
        }
        if (json.has("multipart")) {
            JsonArray multipart = json.getAsJsonArray("multipart");
            for (JsonElement part : multipart) {
                JsonElement apply = part.getAsJsonObject().get("apply");
                List<JsonElement> entries = new ArrayList<>();
                if (apply.isJsonArray()) apply.getAsJsonArray().forEach(entries::add); else entries.add(apply);
                for (JsonElement variant : entries) {
                    validateModel(variant.getAsJsonObject().get("model").getAsString(), seenModels);
                    refs++;
                }
            }
        }
        if (refs == 0)
            throw new AssertionError("No model references in " + path);
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public void assetIntegrity(GameTestHelper helper) {
        Set<String> seenModels = new HashSet<>();

        int blocks = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(MODID))
                continue;
            validateBlockstate(block, seenModels);
            blocks++;
        }
        helper.assertTrue(blocks >= 29, "Expected at least 29 modernindustry blocks, got " + blocks);

        int items = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (!id.getNamespace().equals(MODID))
                continue;
            validateModel(MODID + ":item/" + id.getPath(), seenModels);
            items++;
        }
        helper.assertTrue(items >= 44, "Expected at least 44 modernindustry items, got " + items);

        for (String partial : MACHINE_PARTIALS)
            validateModel(MODID + ":block/" + partial, seenModels);

        for (String machine : MACHINES) {
            JsonObject model = parseJson("assets/modernindustry/models/block/" + machine + ".json");
            helper.assertTrue("minecraft:block/block".equals(model.get("parent").getAsString()),
                    machine + " must be a multi-element overhead model");
            helper.assertTrue(model.getAsJsonArray("elements").size() >= 5,
                    machine + " must have a distinct multi-element silhouette");
        }

        helper.assertTrue(ModCreativeTabs.MAIN_TAB.get().getIconItem().is(ModItems.INDUSTRY_CORE.get()),
                "Creative tab icon must be Industry Core");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public void foundryDefaultModels(GameTestHelper helper) {
        List<String> models = new ArrayList<>(MACHINES);
        models.addAll(List.of("engine_cylinder", "industrial_turbine", "fuel_engine", "reaction_vat_item",
                "reaction_vat_floor", "reaction_vat_wall_north", "fuel_burner_kindled",
                "fuel_burner_none", "fuel_burner_passive", "fuel_burner_seething"));
        for (String id : MACHINE_PARTIALS)
            if (!id.equals("shaft_stub") && !id.equals("electrolyzer_bubbles"))
                models.add(id);
        Set<String> sheets = new HashSet<>();
        for (String id : models) {
            var model = parseJson("assets/modernindustry/models/block/" + id + ".json");
            var textures = model.getAsJsonObject("textures");
            helper.assertTrue(!model.getAsJsonArray("elements").isEmpty(), id + " is empty");
            for (var element : model.getAsJsonArray("elements")) {
                for (var entry : element.getAsJsonObject().getAsJsonObject("faces").entrySet()) {
                    var face = entry.getValue().getAsJsonObject();
                    String sheet = textures.get(face.get("texture").getAsString().substring(1)).getAsString();
                    helper.assertTrue(sheet.startsWith("modernindustry:block/foundry/"), id + " still uses " + sheet);
                    if (sheets.add(sheet)) {
                        var image = readPng(sheet.substring(MODID.length() + 1) + ".png");
                        helper.assertTrue(image.getWidth() == 16 && image.getHeight() == 16
                                && image.getColorModel().hasAlpha(), "Invalid Foundry sheet " + sheet);
                    }
                    if (face.has("uv")) {
                        var uv = face.getAsJsonArray("uv");
                        for (int i = 0; i < 2; i++)
                            helper.assertTrue(uv.get(i).getAsFloat() >= 0 && uv.get(i + 2).getAsFloat() <= 16
                                    && uv.get(i).getAsFloat() < uv.get(i + 2).getAsFloat(), id + " has invalid UVs");
                    }
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public void textureSanity(GameTestHelper helper) {
        for (String cutout : List.of("block/chamber_glass.png")) {
            BufferedImage img = readPng(cutout);
            boolean hasTransparent = false;
            for (int y = 0; y < img.getHeight() && !hasTransparent; y++) {
                for (int x = 0; x < img.getWidth(); x++) {
                    if (((img.getRGB(x, y) >>> 24) & 0xFF) == 0) {
                        hasTransparent = true;
                        break;
                    }
                }
            }
            helper.assertTrue(hasTransparent, cutout + " must keep transparent cutout pixels");
        }
        for (String fluid : List.of("hydrogen", "oxygen", "chlorine", "steam",
                "caustic_solution", "copper_sulfate_solution", "volatile_electrolyte", "synthetic_fuel")) {
            BufferedImage still = readPng("fluid/" + fluid + "_still.png");
            helper.assertTrue(still.getWidth() == 16 && still.getHeight() == 16,
                    fluid + "_still must be 16x16");
            BufferedImage flow = readPng("fluid/" + fluid + "_flow.png");
            boolean validFlow = (flow.getWidth() == 16 && flow.getHeight() == 16)
                    || (flow.getWidth() == 32 && flow.getHeight() == 32);
            helper.assertTrue(validFlow,
                    fluid + "_flow must be 16x16 or 32x32, got " + flow.getWidth() + "x" + flow.getHeight());
        }

        // Verify all 9 fluids have valid bucket items and FluidUtil bucket resolution.
        for (Fluid fluid : List.<Fluid>of(
                ModFluids.HYDROGEN.getSource(),
                ModFluids.OXYGEN.getSource(),
                ModFluids.CHLORINE.getSource(),
                ModFluids.STEAM.getSource(),
                ModFluids.SPENT_STEAM.getSource(),
                ModFluids.CAUSTIC_SOLUTION.getSource(),
                ModFluids.COPPER_SULFATE_SOLUTION.getSource(),
                ModFluids.VOLATILE_ELECTROLYTE.getSource(),
                ModFluids.SYNTHETIC_FUEL.getSource())) {
            helper.assertTrue(fluid.getBucket() != Items.AIR,
                    "Fluid " + BuiltInRegistries.FLUID.getKey(fluid) + " must have a registered bucket item");
            ItemStack filled = FluidUtil.getFilledBucket(new FluidStack(fluid, 1000));
            helper.assertTrue(!filled.isEmpty(),
                    "FluidUtil.getFilledBucket returned empty for " + BuiltInRegistries.FLUID.getKey(fluid));
        }

        // Verify Fuel Burner 4-state textures exist and are 16x16.
        for (String state : List.of("none", "passive", "kindled", "seething")) {
            for (String face : List.of("front", "top")) {
                BufferedImage img = readPng("block/fuel_burner_" + face + "_" + state + ".png");
                helper.assertTrue(img.getWidth() == 16 && img.getHeight() == 16,
                        "fuel_burner_" + face + "_" + state + " must be 16x16");
            }
        }
        helper.succeed();
    }

    private static BufferedImage readPng(String relativeToTextures) {
        byte[] bytes = readResource("assets/modernindustry/textures/" + relativeToTextures);
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null)
                throw new AssertionError("Could not decode PNG " + relativeToTextures);
            return image;
        } catch (IOException e) {
            throw new AssertionError("Could not decode PNG " + relativeToTextures + ": " + e.getMessage());
        }
    }

    private static double averageLuminance(BufferedImage image) {
        double sum = 0.0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int rgb = image.getRGB(x, y);
                sum += 0.2126 * ((rgb >> 16) & 0xFF) + 0.7152 * ((rgb >> 8) & 0xFF) + 0.0722 * (rgb & 0xFF);
            }
        }
        return sum / (image.getWidth() * image.getHeight());
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public void orthogonalPlacementAndWrench(GameTestHelper helper) {
        List<Block> machines = List.of(
                ModBlocks.HYDRAULIC_PRESS.get(), ModBlocks.ELECTROLYZER.get(),
                ModBlocks.ELECTROREFINING_CELL.get(), ModBlocks.CENTRIFUGE.get(),
                ModBlocks.PRECISION_ASSEMBLER.get());

        BlockPos relBelow = new BlockPos(2, 1, 2);
        BlockPos absBelow = helper.absolutePos(relBelow);
        helper.setBlock(relBelow, Blocks.STONE);

        var player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setXRot(0.0f);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absBelow), Direction.UP, absBelow, false);

        for (float yaw : new float[] { 0.0f, 90.0f, 180.0f, 270.0f }) {
            player.setYRot(yaw);
            BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, ItemStack.EMPTY, hit);
            for (Block machine : machines) {
                BlockState placed = machine.getStateForPlacement(context);
                helper.assertTrue(placed != null, "getStateForPlacement returned null");
                Direction facing = placed.getValue(IndustrialMachineBlock.FACING);
                Direction.Axis axis = placed.getValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS);
                helper.assertTrue(axis != facing.getAxis(),
                        "Shaft axis " + axis + " must be orthogonal to facing " + facing);
            }
        }

        IWrenchable wrenchable = (IWrenchable) ModBlocks.HYDRAULIC_PRESS.get();
        BlockState initial = ModBlocks.HYDRAULIC_PRESS.get().defaultBlockState()
                .setValue(IndustrialMachineBlock.FACING, Direction.NORTH)
                .setValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS, Direction.Axis.X);
        BlockState topRotated = wrenchable.getRotatedBlockState(initial, Direction.UP);
        helper.assertTrue(topRotated.getValue(IndustrialMachineBlock.FACING) == Direction.EAST
                        && topRotated.getValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS) == Direction.Axis.Z,
                "Wrench top-click must rotate facing + axis together 90° CW");
        BlockState sideFlipped = wrenchable.getRotatedBlockState(initial, Direction.NORTH);
        helper.assertTrue(sideFlipped.getValue(IndustrialMachineBlock.FACING) == Direction.SOUTH
                        && sideFlipped.getValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS) == Direction.Axis.X,
                "Wrench side-click must flip facing 180° keeping shaft axis intact");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public void requiredRecipesAndAdvancementsLoaded(GameTestHelper helper) {
        List<String> requiredRecipes = List.of(
                "hydraulic_press/gear_blank", "engine_cylinder",
                "hydraulic_press/water_iron_sheet", "hydraulic_press/water_copper_sheet",
                "hydraulic_press/bulk_iron_sheets", "hydraulic_press/bulk_copper_sheets",
                "hydraulic_press/oxygen_roast_iron", "hydraulic_press/oxygen_roast_copper",
                "electrolyzer/water_electrolysis", "electrolyzer/brine_electrolysis",
                "electrorefining/iron_ingot", "electrorefining/copper_ingot",
                "electrorefining/caustic_iron_ingot", "electrorefining/caustic_copper_ingot",
                "centrifuge/copper_sulfate_separation", "centrifuge/caustic_recovery",
                "precision_assembler/industrial_component",
                "sequenced_assembly/industry_core",
                "salt");
        Set<String> recipeIds = new HashSet<>();
        helper.getLevel().getRecipeManager().getRecipes().stream()
                .filter(holder -> holder.id().getNamespace().equals(MODID))
                .forEach(holder -> recipeIds.add(holder.id().getPath()));
        for (String id : requiredRecipes)
            helper.assertTrue(recipeIds.contains(id), "Missing recipe modernindustry:" + id);
        helper.assertTrue(!recipeIds.contains("hydraulic_press/iron_sheet"),
                "Duplicate plain iron sheet recipe should be removed");
        helper.assertTrue(!recipeIds.contains("hydraulic_press/refined_iron_plate")
                        && !recipeIds.contains("hydraulic_press/refined_copper_plate"),
                "Obsolete refined plate recipes should be removed");

        ServerAdvancementManager advancements = helper.getLevel().getServer().getAdvancements();
        for (String id : List.of("root", "first_gas", "electrorefining", "first_component")) {
            helper.assertTrue(advancements.get(ModernIndustry.asResource(id)) != null,
                    "Missing advancement modernindustry:" + id);
        }
        helper.succeed();
    }
}
