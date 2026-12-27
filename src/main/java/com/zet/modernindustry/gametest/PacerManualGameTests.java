package com.zet.modernindustry.gametest;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;

import com.google.gson.JsonParser;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.pacer.PacerManual;

import net.minecraft.core.BlockPos;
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
        h.assertTrue(content.pages().size() == PacerManual.PAGE_COUNT, "Unexpected manual page count");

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
            h.assertTrue(lang.has("modernindustry.ponder.pacer_manual.header"), "Missing pacer_manual header");
            for (int i = 1; i <= 10; i++)
                h.assertTrue(lang.has("modernindustry.ponder.pacer_manual.text_" + i), "Missing pacer_manual text_" + i);
            for (int i = 1; i <= 9; i++)
                h.assertTrue(lang.has("modernindustry.ponder.pacer_power.text_" + i), "Missing pacer_power text_" + i);
        } catch (Exception e) {
            h.fail("Failed reading en_us.json: " + e.getMessage());
            return;
        }

        var ponderStream = openResource("assets/modernindustry/ponder/pacer_manual.nbt");
        h.assertTrue(ponderStream != null, "Missing ponder/pacer_manual.nbt");
        try (var raw = ponderStream;
             var gz = new GZIPInputStream(new ByteArrayInputStream(raw.readAllBytes()))) {
            var bytes = gz.readAllBytes();
            h.assertTrue(bytes.length > 64 && bytes[0] == 10, "pacer_manual.nbt is empty or invalid NBT compound");
        } catch (Exception e) {
            h.fail("Failed reading pacer_manual.nbt: " + e.getMessage());
            return;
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
