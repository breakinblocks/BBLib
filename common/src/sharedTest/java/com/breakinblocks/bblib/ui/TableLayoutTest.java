package com.breakinblocks.bblib.ui;

import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.doc.BuiltUi;
import com.breakinblocks.bblib.ui.doc.JavaExporter;
import com.breakinblocks.bblib.ui.doc.UiBuilder;
import com.breakinblocks.bblib.ui.doc.UiDocument;
import com.breakinblocks.bblib.ui.doc.UiNode;
import com.breakinblocks.bblib.ui.geom.Anchor;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.layout.CellLayout;
import com.breakinblocks.bblib.ui.layout.GridLayout;
import com.breakinblocks.bblib.ui.layout.TableLayout;
import com.breakinblocks.bblib.ui.layout.TrackSize;
import com.breakinblocks.bblib.ui.widget.Spacer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TableLayoutTest {
    private static Panel panel(TableLayout layout) {
        return new Panel(new Rect(0, 0, 100, 60)).layout(layout);
    }

    @Test
    void autoColumnFitsItsContentAndStarTakesTheRest() {
        Panel panel = panel(TableLayout.create(2, 1).columnSizes("auto, *").gap(4, 4));
        Widget label = panel.add(new Spacer(30, 10), LayoutData.cell(0, 0));
        Widget field = panel.add(new Spacer(10, 10), LayoutData.cell(1, 0).fill(true));
        panel.layoutNow();
        assertEquals(new Rect(0, 0, 30, 10), label.bounds());
        assertEquals(new Rect(34, 0, 66, 10), field.bounds());
    }

    @Test
    void starWeightsShareSpareSpaceAndFixedTracksKeepTheirSize() {
        Panel panel = panel(TableLayout.create(3, 1).columnSizes("20, *, 3*"));
        Widget fixed = panel.add(new Spacer(1, 1), LayoutData.cell(0, 0).fill(true));
        Widget one = panel.add(new Spacer(1, 1), LayoutData.cell(1, 0).fill(true));
        Widget three = panel.add(new Spacer(1, 1), LayoutData.cell(2, 0).fill(true));
        panel.layoutNow();
        assertEquals(20, fixed.width());
        assertEquals(20, one.width());
        assertEquals(60, three.width());
        assertEquals(40, three.x());
    }

    @Test
    void extraChildrenAddRowsInsteadOfOverflowingTheLastOne() {
        TableLayout layout = TableLayout.create(1, 1).gap(2, 2);
        Panel panel = panel(layout);
        Widget first = panel.add(new Spacer(10, 10));
        Widget second = panel.add(new Spacer(10, 12));
        Widget third = panel.add(new Spacer(10, 10));
        panel.layoutNow();
        assertEquals(0, first.y());
        assertEquals(12, second.y());
        assertEquals(26, third.y());
        assertEquals(new Size(10, 36), layout.measure(panel));
    }

    @Test
    void spansGrowTheLastAutoColumnOnlyWhenTheyNeedTo() {
        TableLayout layout = TableLayout.create(2, 2).gap(2, 0);
        Panel panel = panel(layout);
        panel.add(new Spacer(10, 5), LayoutData.cell(0, 0));
        panel.add(new Spacer(10, 5), LayoutData.cell(1, 0));
        panel.add(new Spacer(40, 5), LayoutData.cell(0, 1).span(2, 1));
        CellLayout.Tracks tracks = layout.tracks(panel, new Rect(0, 0, 100, 60));
        assertArrayEquals(new int[]{10, 28}, tracks.columnSizes());
        assertEquals(new Rect(0, 5, 40, 5), tracks.cell(0, 1, 2, 1));
    }

    @Test
    void measuringCountsStarColumnsByTheirContent() {
        TableLayout layout = TableLayout.create(2, 1).columnSizes("auto, *").gap(4, 0);
        Panel panel = panel(layout);
        panel.add(new Spacer(30, 10), LayoutData.cell(0, 0));
        panel.add(new Spacer(50, 14), LayoutData.cell(1, 0));
        assertEquals(new Size(84, 14), layout.measure(panel));
    }

    @Test
    void anchorAndMarginPlaceAChildInsideItsCell() {
        Panel panel = panel(TableLayout.create(2, 1).columnSizes("*, *").rowSizes("20"));
        Widget centered = panel.add(new Spacer(10, 10), LayoutData.cell(0, 0).anchor(Anchor.CENTER));
        Widget inset = panel.add(new Spacer(10, 10), LayoutData.cell(1, 0).margin(2).fill(true));
        panel.layoutNow();
        assertEquals(new Rect(20, 5, 10, 10), centered.bounds());
        assertEquals(new Rect(52, 2, 46, 16), inset.bounds());
    }

    @Test
    void trackSizesParseAndUnreadableOnesBecomeAuto() {
        assertEquals(List.of(TrackSize.AUTO, TrackSize.star(1), TrackSize.star(2.5f), TrackSize.fixed(40)),
                TrackSize.parseList("auto, *, 2.5*, 40"));
        assertEquals(List.of(TrackSize.AUTO, TrackSize.AUTO, TrackSize.AUTO), TrackSize.parseList("wide, -3, 0*"));
        assertTrue(TrackSize.parseList(" ").isEmpty());
    }

    @Test
    void gridReportsItsTracksWithoutChangingItsLayout() {
        GridLayout layout = GridLayout.split(2, 2, 4, 4);
        Panel panel = new Panel(new Rect(0, 0, 104, 64)).layout(layout);
        Widget last = panel.add(new Spacer(1, 1), LayoutData.cell(1, 1).fill(true));
        panel.layoutNow();
        assertEquals(new Rect(54, 34, 50, 30), last.bounds());
        CellLayout.Tracks tracks = layout.tracks(panel, new Rect(0, 0, 104, 64));
        assertEquals(new Rect(54, 34, 50, 30), tracks.cell(1, 1, 1, 1));
        assertEquals(1, layout.placements(panel).get(0).row());
    }

    @Test
    void emptyTracksTakeTheEmptySizeOnlyWhenAskedTo() {
        TableLayout layout = TableLayout.create(2, 2).columnSizes("auto, *").gap(2, 2);
        Panel panel = panel(layout);
        Rect content = new Rect(0, 0, 100, 60);
        assertArrayEquals(new int[]{0, 0}, layout.tracks(panel, content).rowSizes());
        layout.emptyTrackSize(16);
        CellLayout.Tracks tracks = layout.tracks(panel, content);
        assertArrayEquals(new int[]{16, 16}, tracks.rowSizes());
        assertArrayEquals(new int[]{16, 82}, tracks.columnSizes());
        panel.add(new Spacer(30, 10), LayoutData.cell(0, 0));
        assertArrayEquals(new int[]{10, 16}, layout.tracks(panel, content).rowSizes());
    }

    @Test
    void tracksFindTheCellUnderAPoint() {
        CellLayout.Tracks tracks = CellLayout.Tracks.of(new int[]{10, 20}, new int[]{5}, new Rect(0, 0, 40, 10), 4, 0);
        assertEquals(-1, tracks.columnAt(-1));
        assertEquals(0, tracks.columnAt(0));
        assertEquals(0, tracks.columnAt(12));
        assertEquals(1, tracks.columnAt(14));
        assertEquals(1, tracks.columnAt(33));
        assertEquals(-1, tracks.columnAt(34));
        assertEquals(-1, tracks.rowAt(5));
    }

    private static UiDocument tableDocument() {
        UiNode root = new UiNode("panel").prop("layout", "table").prop("columns", 2).prop("rows", 2).prop("gap", 4)
                .prop("columnSizes", "auto, *")
                .child(new UiNode("spacer").id("label").prop("w", 30).prop("h", 10).layout("column", 0).layout("row", 0))
                .child(new UiNode("spacer").id("field").prop("w", 10).prop("h", 10).layout("column", 1).layout("row", 0).layout("fill", true));
        return new UiDocument("Table", 100, 60, root);
    }

    @Test
    void layoutFilesBuildATableAndSurviveARoundTrip() {
        UiDocument doc = UiDocument.fromJsonString(tableDocument().toJsonString());
        BuiltUi ui = new UiBuilder(doc).build();
        Panel root = (Panel) ui.root();
        root.setSize(100, 60);
        root.layoutNow();
        assertInstanceOf(TableLayout.class, root.layoutStrategy());
        assertEquals(new Rect(34, 0, 66, 10), ui.get("field", Spacer.class).bounds());
    }

    @Test
    void javaExportWritesTheTableSizes() {
        String code = JavaExporter.export(tableDocument());
        assertTrue(code.contains("TableLayout.create(2, 2).gap(4, 4).columnSizes(\"auto, *\")"), code);
        assertTrue(code.contains("import com.breakinblocks.bblib.ui.layout.TableLayout;"), code);
    }
}
