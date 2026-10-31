package com.breakinblocks.bblib.ui;

import com.breakinblocks.bblib.ui.color.Themes;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.debug.UiInspector;
import com.breakinblocks.bblib.ui.geom.Insets;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.layout.LinearLayout;
import com.breakinblocks.bblib.ui.widget.TextField;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UiInspectorTest {
    @Test
    void hoverFindsTheDeepestVisibleWidget() {
        UiRoot root = new UiRoot(Themes.DARK);
        root.setBounds(new Rect(0, 0, 400, 300));
        root.setScreenSize(400, 300);
        Panel outer = new Panel(new Rect(10, 10, 200, 100));
        TextField field = new TextField(new Rect(5, 5, 50, 14));
        TextField hidden = new TextField(new Rect(5, 30, 50, 14));
        hidden.setVisible(false);
        outer.add(field);
        outer.add(hidden);
        root.add(outer);
        assertSame(field, UiInspector.hovered(root, 20, 20));
        assertSame(outer, UiInspector.hovered(root, 20, 45));
        assertSame(outer, UiInspector.hovered(root, 150, 90));
        assertNull(UiInspector.hovered(root, 300, 250));
    }

    @Test
    void laterSiblingsWinWhenTheyOverlap() {
        UiRoot root = new UiRoot(Themes.DARK);
        root.setBounds(new Rect(0, 0, 400, 300));
        root.setScreenSize(400, 300);
        TextField below = new TextField(new Rect(0, 0, 100, 14));
        TextField above = new TextField(new Rect(50, 0, 100, 14));
        root.add(below);
        root.add(above);
        assertSame(above, UiInspector.hovered(root, 60, 5));
        assertSame(below, UiInspector.hovered(root, 20, 5));
    }

    @Test
    void layoutDataSummaryListsOnlyNonDefaults() {
        assertEquals("", UiInspector.layoutData(LayoutData.create()));
        assertEquals("size=40xauto weight=1.0 fill margin=1,2,3,4",
                UiInspector.layoutData(LayoutData.weighted(1).fill(true).width(40).margin(new Insets(1, 2, 3, 4))));
    }

    @Test
    void namesUseIdsAndSkipAnonymousClasses() {
        TextField named = new TextField().id("search");
        assertEquals("TextField#search", UiInspector.name(named));
        TextField anonymous = new TextField() {
        };
        assertEquals("TextField", UiInspector.name(anonymous));
    }

    @Test
    void dumpIndentsChildrenWithBoundsAndLayout() {
        Panel panel = new Panel(new Rect(0, 0, 100, 50)).layout(LinearLayout.vertical(2));
        panel.id("form");
        TextField field = new TextField(new Rect(0, 0, 80, 14));
        field.setVisible(false);
        panel.add(field, LayoutData.create().height(14));
        String dump = UiInspector.dump(panel);
        assertEquals("Panel#form [0,0 100x50] layout=LinearLayout\n  TextField [0,0 80x14] {size=autox14} (hidden)\n", dump);
    }
}
