package com.zet.modernindustry.gametest;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.pacer.PacerManual;
import com.zet.modernindustry.power.pacer.PacerPartBlock;
import com.zet.modernindustry.registry.PacerBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class PacerManualGameTests {
    @GameTest(template = "empty")
    public static void manualBookLecternAndNbt(GameTestHelper h) {
        var stack = PacerManual.createStack();
        h.assertTrue(stack.is(Items.WRITTEN_BOOK), "Manual must be a vanilla written_book");
        h.assertTrue(stack.is(ItemTags.LECTERN_BOOKS), "Manual must be in minecraft:lectern_books");
        h.assertTrue(stack.has(DataComponents.ITEM_NAME), "Manual must define translatable ITEM_NAME");
        h.assertTrue(Boolean.FALSE.equals(stack.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE)),
                "Manual glint override should be false");
        var content = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
        h.assertTrue(content != null && content.resolved(), "Manual WrittenBookContent must be resolved");
        h.assertTrue(content.title().raw().length() <= 16, "Manual title exceeds WrittenBookContent.TITLE_LENGTH");
        h.assertTrue(PacerManual.AUTHOR.equals(content.author()), "Unexpected manual author");
        h.assertTrue(PacerManual.PAGE_COUNT == 12 && content.pages().size() == PacerManual.PAGE_COUNT, "Unexpected manual page count");

        var pos = new BlockPos(2, 1, 2);
        h.setBlock(pos, Blocks.LECTERN);
        var placed = LecternBlock.tryPlaceBook(null, h.getLevel(), h.absolutePos(pos), h.getBlockState(pos), stack.copy());
        h.assertTrue(placed, "Vanilla Lectern rejected PACER Operator's Manual");
        h.assertTrue(h.getBlockState(pos).getValue(LecternBlock.HAS_BOOK), "Lectern HAS_BOOK did not set");
        LecternBlockEntity lectern = h.getBlockEntity(pos);
        h.assertTrue(lectern.hasBook(), "LecternBlockEntity.hasBook() returned false");

        var reg = h.getLevel().registryAccess();
        var tag = lectern.saveWithFullMetadata(reg);
        lectern.loadWithComponents(tag, reg);
        var reloaded = lectern.getBook().get(DataComponents.WRITTEN_BOOK_CONTENT);
        h.assertTrue(lectern.hasBook() && reloaded != null && reloaded.resolved()
                && reloaded.pages().size() == PacerManual.PAGE_COUNT, "Lectern NBT round-trip lost manual content");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void manualBookRecipeAndAssets(GameTestHelper h) {
        var recipe = h.getLevel().getRecipeManager().byKey(ModernIndustry.asResource("pacer_manual"));
        h.assertTrue(recipe.isPresent(), "Missing recipe modernindustry:pacer_manual");
        var result = recipe.get().value().getResultItem(h.getLevel().registryAccess());
        h.assertTrue(result.is(Items.WRITTEN_BOOK), "Recipe result is not minecraft:written_book");
        WrittenBookContent content = result.get(DataComponents.WRITTEN_BOOK_CONTENT);
        h.assertTrue(content != null && content.resolved() && content.pages().size() == PacerManual.PAGE_COUNT,
                "Recipe output missing resolved WrittenBookContent");

        var langStream = openResource("assets/modernindustry/lang/en_us.json");
        h.assertTrue(langStream != null, "Missing en_us.json");
        try (var reader = new InputStreamReader(langStream, StandardCharsets.UTF_8)) {
            var lang = JsonParser.parseReader(reader).getAsJsonObject();
            h.assertTrue(lang.has("item.modernindustry.pacer_manual"), "Missing manual item name");
            for (int i = 1; i <= PacerManual.PAGE_COUNT; i++) {
                var key = "book.modernindustry.pacer_manual.page_" + i;
                h.assertTrue(lang.has(key), "Missing translation " + key);
                var text = lang.get(key).getAsString();
                var visible = text.replaceAll("§.", "");
                h.assertTrue(!visible.isBlank() && visible.length() <= 260 && !visible.contains("%"),
                        "Invalid manual page text for " + key + " (len=" + visible.length() + ")");
            }
            var chapters = Map.ofEntries(
                    Map.entry("pacer_cavity", 8), Map.entry("pacer_dome", 10),
                    Map.entry("pacer_power", 9), Map.entry("pacer_manual", 10),
                    Map.entry("pacer_mega", 6), Map.entry("cavity_dissolver", 6),
                    Map.entry("drop_breech", 5), Map.entry("pressure_relief_valve", 5),
                    Map.entry("flash_exchanger", 4), Map.entry("thermal_accumulator", 4),
                    Map.entry("pacer_byproducts", 5));
            for (var entry : chapters.entrySet()) {
                String id = entry.getKey();
                String prefix = "modernindustry.ponder." + id + ".";
                h.assertTrue(lang.has(prefix + "header"), "Missing " + id + " header");
                for (int i = 1; i <= entry.getValue(); i++) {
                    var caption = lang.get(prefix + "text_" + i);
                    h.assertTrue(caption != null && !caption.getAsString().isBlank()
                            && !caption.getAsString().contains("%"), "Invalid " + id + " caption " + i);
                }
                h.assertTrue(!lang.has(prefix + "text_" + (entry.getValue() + 1)), "Stale caption for " + id);
                try (var raw = openResource("assets/modernindustry/ponder/" + id + ".nbt")) {
                    h.assertTrue(raw != null, "Missing " + id + " structure");
                    try (var gz = new GZIPInputStream(raw)) {
                        var bytes = gz.readAllBytes();
                        h.assertTrue(bytes.length > 64 && bytes[0] == 10, "Invalid " + id + " template");
                    }
                }
            }
        } catch (Exception e) {
            h.fail("PACER book or Ponder resources: " + e.getMessage());
            return;
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void createTooltipSequences(GameTestHelper h) {
        try (var reader = new InputStreamReader(openResource("assets/modernindustry/lang/en_us.json"),
                StandardCharsets.UTF_8)) {
            var lang = JsonParser.parseReader(reader).getAsJsonObject();
            for (var key : lang.keySet()) {
                if (!key.contains(".modernindustry.") || !key.contains(".tooltip.")) continue;
                String value = lang.get(key).getAsString();
                h.assertTrue(!value.isBlank() && !value.contains("%"), "Invalid tooltip " + key);
                String prefix = key.substring(0, key.lastIndexOf('.') + 1);
                String tail = key.substring(prefix.length());
                if (tail.startsWith("condition") || tail.startsWith("control"))
                    h.assertTrue(!value.contains("_"), "Formatting in tooltip header " + key);
                checkPair(h, lang, prefix, tail, "condition", "behaviour");
                checkPair(h, lang, prefix, tail, "control", "action");
            }
            for (String id : new String[] {"borehole_casing", "cavity_dissolver"})
                h.assertTrue(lang.has("block.modernindustry." + id + ".tooltip.control1"), "Missing control for " + id);
        } catch (Exception e) {
            h.fail("Create tooltip check failed " + e);
            return;
        }
        h.succeed();
    }

    // Create stops reading each series independently at its first missing number.
    private static void checkPair(GameTestHelper h, JsonObject lang, String prefix, String tail,
            String header, String body) {
        if (!tail.startsWith(header) && !tail.startsWith(body)) return;
        int n = Integer.parseInt(tail.substring(tail.startsWith(header) ? header.length() : body.length()));
        h.assertTrue(n >= 1 && lang.has(prefix + header + n) && lang.has(prefix + body + n)
                && (n == 1 || lang.has(prefix + header + (n - 1))), "Missing tooltip pair at " + prefix + tail);
    }

    @GameTest(template = "empty")
    public static void connectedGlassCullsOnlyMatchingNeighbors(GameTestHelper h) {
        var glass = PacerBlocks.ARMORED_VIEWPORT.get().defaultBlockState();
        var locked = glass.setValue(PacerPartBlock.ASSEMBLED, true);
        var casing = PacerBlocks.MEGA_TURBINE_CASING.get().defaultBlockState();
        for (Direction side : Direction.values()) {
            h.assertTrue(glass.skipRendering(glass, side) && locked.skipRendering(locked, side)
                    && casing.skipRendering(casing, side), "Visible internal plane on " + side);
            h.assertTrue(!glass.skipRendering(locked, side) && !locked.skipRendering(glass, side)
                    && !casing.skipRendering(locked, side), "Distinct frames merged on " + side);
        }
        h.succeed();
    }

    private static InputStream openResource(String path) {
        var modPath = ModList.get().getModFileById(ModernIndustry.MODID).getFile().findResource(path.split("/"));
        try {
            if (java.nio.file.Files.exists(modPath)) return java.nio.file.Files.newInputStream(modPath);
        } catch (Exception ignored) {
        }
        return PacerManualGameTests.class.getClassLoader().getResourceAsStream(path);
    }
}
