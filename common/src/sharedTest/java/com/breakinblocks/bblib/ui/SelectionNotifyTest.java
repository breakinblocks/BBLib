package com.breakinblocks.bblib.ui;

import com.breakinblocks.bblib.ui.widget.ListView;
import com.breakinblocks.bblib.ui.widget.PagedGrid;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SelectionNotifyTest {
    private final List<String> items = List.of("a", "b", "c");
    private final List<String> seen = new ArrayList<>();

    private ListView<String> list() {
        return ListView.simple(() -> items, Component::literal).onSelect(seen::add);
    }

    private PagedGrid<String> grid() {
        return new PagedGrid<String>(() -> items, 3, (g, item, index, cell, hovered) -> {
        }).onSelect(seen::add);
    }

    @Test
    void listSelectNotifiesUnlessToldNotTo() {
        ListView<String> list = list();
        list.select(1);
        list.select(2, false);
        assertEquals(List.of("b"), seen);
        assertEquals("c", list.selectedItem());
    }

    @Test
    void listSelectItemIsSilentUnlessAsked() {
        ListView<String> list = list();
        list.selectItem("c");
        assertEquals(List.of(), seen);
        list.selectItem("a", true);
        assertEquals(List.of("a"), seen);
        assertEquals(0, list.selectedIndex());
    }

    @Test
    void listSelectingAMissingItemClearsTheSelection() {
        ListView<String> list = list();
        list.select(1);
        list.selectItem("zzz", true);
        assertEquals(-1, list.selectedIndex());
        assertEquals(List.of("b"), seen);
    }

    @Test
    void gridFollowsTheSameRules() {
        PagedGrid<String> grid = grid();
        grid.select(0);
        grid.selectItem("b");
        grid.selectItem("c", true);
        grid.select(1, false);
        assertEquals(List.of("a", "c"), seen);
        assertEquals("b", grid.selectedItem());
        grid.select(7);
        assertNull(grid.selectedItem());
        assertEquals(List.of("a", "c"), seen);
    }
}
