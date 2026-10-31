package com.breakinblocks.bblib.ui;

import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.widget.FormRows;
import com.breakinblocks.bblib.ui.widget.Label;
import com.breakinblocks.bblib.ui.widget.TextField;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FormRowsTest {
    private FormRows form() {
        FormRows form = new FormRows().labelWidth(50).rowHeight(14).gap(4).labelGap(6).sectionGap(4);
        form.setBounds(new Rect(0, 0, 200, 200));
        return form;
    }

    @Test
    void rowsStackWithLabelsInTheirOwnColumn() {
        FormRows form = form();
        TextField a = new TextField();
        TextField b = new TextField();
        form.row("A", a).row("B", b);
        form.layoutNow();
        assertEquals(new Rect(56, 0, 144, 14), a.bounds());
        assertEquals(new Rect(56, 18, 144, 14), b.bounds());
        Label label = form.labelOf(a);
        assertNotNull(label);
        assertEquals(new Rect(0, 2, 50, FormRows.LABEL_HEIGHT), label.bounds());
    }

    @Test
    void hiddenControlsTakeTheirLabelAndSpaceWithThem() {
        FormRows form = form();
        TextField a = new TextField();
        TextField b = new TextField();
        TextField c = new TextField();
        form.row("A", a).row("B", b).row("C", c);
        b.setVisible(false);
        form.layoutNow();
        assertFalse(form.labelOf(b).isVisible());
        assertEquals(18, c.y());
    }

    @Test
    void fixedWidthControlsKeepTheirWidth() {
        FormRows form = form();
        TextField narrow = new TextField();
        narrow.layout(LayoutData.create().width(40));
        form.row("N", narrow);
        form.layoutNow();
        assertEquals(new Rect(56, 0, 40, 14), narrow.bounds());
    }

    @Test
    void sectionsAndFullRowsSpanTheWidth() {
        FormRows form = form();
        TextField a = new TextField();
        TextField full = new TextField();
        form.row("A", a).section("Second").full(full, 20);
        form.layoutNow();
        Label section = (Label) form.entries().get(1).widget();
        assertEquals(new Rect(0, 14 + 4 + 4, 200, FormRows.SECTION_HEIGHT), section.bounds());
        assertEquals(new Rect(0, 22 + FormRows.SECTION_HEIGHT + 4, 200, 20), full.bounds());
    }

    @Test
    void measuredHeightMatchesTheRows() {
        FormRows form = form();
        form.row("A", new TextField()).row("B", new TextField());
        assertEquals(32, form.preferredSize().h());
    }

    @Test
    void removingAControlRemovesItsLabelAndEntry() {
        FormRows form = form();
        TextField a = new TextField();
        TextField b = new TextField();
        form.row("A", a).row("B", b);
        Label label = form.labelOf(a);
        form.remove(a);
        assertEquals(1, form.entries().size());
        assertFalse(form.children().contains(label));
        assertFalse(form.children().contains(a));
        form.layoutNow();
        assertEquals(0, b.y());
    }
}
