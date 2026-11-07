package com.breakinblocks.bblib.ui;

import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.widget.ListView;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ListViewEdgeScrollTest {
    private static ListView<String> list(int count) {
        List<String> items = new ArrayList<>();
        for (int i = 0; i < count; i++) items.add("row" + i);
        ListView<String> list = ListView.simple(() -> items, Component::literal).rowHeight(11);
        list.setBounds(new Rect(0, 0, 100, 50));
        return list;
    }

    private static int firstRowY(ListView<String> list) {
        return list.rowRect(0).y();
    }

    @Test
    void scrollsOnlyNearTheEdgesAndInsideTheWidth() {
        ListView<String> list = list(40);
        int top = firstRowY(list);
        assertFalse(list.scrollNearEdge(50, 25));
        assertFalse(list.scrollNearEdge(150, 45));
        assertEquals(top, firstRowY(list));
        assertTrue(list.scrollNearEdge(50, 45));
        assertTrue(firstRowY(list) < top);
        assertTrue(list.scrollNearEdge(50, 2));
        assertEquals(top, firstRowY(list));
    }

    @Test
    void stopsAtTheEndsAndReportsNoChange() {
        ListView<String> list = list(40);
        assertFalse(list.scrollNearEdge(50, 2));
        list.setScroll(list.maxScroll());
        assertFalse(list.scrollNearEdge(50, 45));
        assertFalse(list(2).scrollNearEdge(50, 45));
    }

    @Test
    void keepsScrollingWhenTheCursorIsJustOutside() {
        ListView<String> list = list(40);
        assertTrue(list.scrollNearEdge(50, 55));
        assertFalse(list.scrollNearEdge(50, 80));
    }
}
