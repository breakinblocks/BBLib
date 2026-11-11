package com.breakinblocks.bblib.ui;

import com.breakinblocks.bblib.ui.core.Overflow;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.widget.ListView;
import com.breakinblocks.bblib.ui.widget.ScrollPanel;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OverflowTest {
    private static ListView<String> list(int count) {
        List<String> items = new ArrayList<>();
        for (int i = 0; i < count; i++) items.add("row" + i);
        return ListView.simple(() -> items, Component::literal).rowHeight(12);
    }

    @Test
    void listTallerThanItsParentScrollsWithinTheReachablePart() {
        Panel top = new Panel(new Rect(0, 0, 300, 300));
        Panel table = new Panel(new Rect(10, 20, 200, 60));
        top.add(table);
        ListView<String> list = list(10);
        list.setBounds(new Rect(0, 10, 200, 120));
        table.add(list);

        assertEquals(new Rect(0, 0, 200, 50), list.frame());
        assertEquals(48, list.viewHeight());
        assertTrue(list.maxScroll() > 0);
        list.setScroll(list.maxScroll());
        Rect last = list.rowRect(9);
        assertTrue(last.bottom() <= list.frame().bottom());
        assertEquals(9, list.indexAt(20, last.y() + 2));
        assertTrue(Overflow.overflowsParent(list));
    }

    @Test
    void listThatFitsKeepsItsOwnBounds() {
        Panel top = new Panel(new Rect(0, 0, 300, 300));
        Panel table = new Panel(new Rect(10, 20, 200, 200));
        top.add(table);
        ListView<String> list = list(10);
        list.setBounds(new Rect(0, 10, 200, 130));
        table.add(list);

        assertEquals(list.localRect(), list.frame());
        assertEquals(0, list.maxScroll());
        assertFalse(Overflow.overflowsParent(list));
    }

    @Test
    void overflowInsideAScrollPanelIsReachableByScrolling() {
        Panel top = new Panel(new Rect(0, 0, 300, 300));
        ScrollPanel scroll = new ScrollPanel(new Rect(0, 0, 200, 100));
        top.add(scroll);
        Panel inner = new Panel(new Rect(0, 0, 200, 400));
        scroll.add(inner);
        ListView<String> list = list(10);
        list.setBounds(new Rect(0, 150, 200, 200));
        inner.add(list);

        assertEquals(list.localRect(), list.frame());
        assertFalse(Overflow.overflowsParent(inner));
        assertFalse(Overflow.overflowsParent(list));
    }

    @Test
    void revealingTheLastRowShowsAllOfIt() {
        ListView<String> list = list(10);
        list.setBounds(new Rect(0, 0, 100, 50));
        list.select(9);
        Rect last = list.rowRect(9);
        assertTrue(last.bottom() <= list.frame().bottom() - 1);
    }
}
