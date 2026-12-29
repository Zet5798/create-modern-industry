package com.zet.modernindustry.power.pacer;

import java.util.List;
import java.util.stream.IntStream;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

/** Builds the lectern-compatible PACER Operator's Manual using a vanilla written book. */
public final class PacerManual {
    public static final String TITLE = "PACER Manual";
    public static final String AUTHOR = "Modern Industry";
    public static final int PAGE_COUNT = 12;

    private PacerManual() {}

    public static ItemStack createStack() {
        List<Filterable<Component>> pages = IntStream.rangeClosed(1, PAGE_COUNT)
                .mapToObj(i -> Filterable.<Component>passThrough(
                        Component.translatable("book.modernindustry.pacer_manual.page_" + i)))
                .toList();
        ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
        stack.set(DataComponents.ITEM_NAME, Component.translatable("item.modernindustry.pacer_manual"));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
        stack.set(DataComponents.WRITTEN_BOOK_CONTENT,
                new WrittenBookContent(Filterable.passThrough(TITLE), AUTHOR, 0, pages, true));
        return stack;
    }
}
