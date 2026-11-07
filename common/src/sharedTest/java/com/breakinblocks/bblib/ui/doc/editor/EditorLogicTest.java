package com.breakinblocks.bblib.ui.doc.editor;

import com.breakinblocks.bblib.ui.doc.PropertySpec;
import com.breakinblocks.bblib.ui.doc.UiDocument;
import com.breakinblocks.bblib.ui.doc.UiNode;
import com.breakinblocks.bblib.ui.doc.WidgetTypes;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.layout.CellLayout.Cell;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EditorLogicTest {
    private static UiDocument doc() {
        UiNode root = new UiNode("window").prop("layout", "vertical")
                .child(new UiNode("panel").id("abs")
                        .child(new UiNode("button").id("b").prop("x", 4).prop("y", 6)))
                .child(new UiNode("panel").id("anchored").prop("layout", "anchor")
                        .child(new UiNode("label").id("l").layout("anchor", "center").layout("offsetX", 3)))
                .child(new UiNode("form").id("form").child(new UiNode("textfield").id("t")))
                .child(new UiNode("tabs").id("tabs").child(new UiNode("panel").id("page")));
        return new UiDocument("Test", 200, 100, root);
    }

    @Test
    void movingIntoAnotherContainerAdaptsTheWidget() {
        UiDocument doc = doc();
        UiNode root = doc.root();
        UiNode button = root.findById("b");
        UiNode vertical = new UiNode("panel").id("v").prop("layout", "vertical");
        root.child(vertical);

        assertTrue(EditorRules.moveNodes(doc, List.of(button), EditorRules.Drop.into(vertical, 0)));
        assertSame(vertical, root.parentOf(button));
        assertFalse(button.props().containsKey("x"));
        assertEquals(true, button.layout().get("fill"));

        UiNode absolute = root.findById("abs");
        button.layout("height", 30);
        assertTrue(EditorRules.moveNodes(doc, List.of(button), EditorRules.Drop.at(absolute, 0, 12, 16)));
        assertEquals(12, button.prop("x"));
        assertEquals(16, button.prop("y"));
        assertEquals(30, button.prop("h"));
        assertFalse(button.layout().containsKey("fill"));
        assertFalse(button.layout().containsKey("height"));
    }

    @Test
    void dropsRefuseToPutAWidgetInsideItself() {
        UiDocument doc = doc();
        UiNode root = doc.root();
        UiNode panel = root.findById("abs");
        UiNode inner = root.findById("b");
        assertFalse(EditorRules.canDrop(panel, List.of(panel)));
        assertFalse(EditorRules.canDrop(inner, List.of()));
        assertFalse(EditorRules.moveNodes(doc, List.of(panel), EditorRules.Drop.into(panel, 0)));
        assertSame(root, root.parentOf(panel));
        assertNull(EditorRules.treeDrop(root, inner, 0.5, List.of(panel)));
    }

    @Test
    void reorderingCountsPositionsWithoutTheMovedWidgets() {
        UiDocument doc = doc();
        UiNode root = doc.root();
        UiNode first = root.children().get(0);
        UiNode second = root.children().get(1);
        UiNode third = root.children().get(2);
        assertTrue(EditorRules.moveNodes(doc, List.of(first), EditorRules.Drop.into(root, 1)));
        assertEquals(List.of(second, first, third), root.children().subList(0, 3));
        assertFalse(EditorRules.moveNodes(doc, List.of(first), EditorRules.Drop.into(root, 1)));
    }

    @Test
    void movingToATableTakesTheNextFreeCell() {
        UiDocument doc = doc();
        UiNode root = doc.root();
        UiNode table = new UiNode("panel").id("table");
        EditorRules.configureTable(table, 2, 1);
        UiNode taken = new UiNode("label").id("taken");
        table.child(taken);
        root.child(table);
        UiNode button = root.findById("b");

        EditorRules.Drop drop = EditorRules.Drop.cell(table, 1, 0, 0);
        assertEquals(new Cell(1, 0, 1, 1), EditorRules.dropCell(root, List.of(button), drop));
        assertFalse(EditorRules.dropBlocked(root, List.of(button), drop));
        assertTrue(EditorRules.moveNodes(doc, List.of(button), drop));
        assertEquals(new Cell(1, 0, 1, 1), EditorRules.cells(table).get(button));
        assertEquals(new Cell(0, 0, 1, 1), EditorRules.cells(table).get(taken));

        EditorRules.moveNodes(doc, List.of(button), EditorRules.Drop.cell(table, 0, 0, 0));
        assertEquals(new Cell(0, 0, 1, 1), EditorRules.cells(table).get(button));
        assertEquals(new Cell(1, 0, 1, 1), EditorRules.cells(table).get(taken));

        UiNode field = root.findById("t");
        assertTrue(EditorRules.moveNodes(doc, List.of(field), EditorRules.Drop.into(table, 2)));
        assertEquals(new Cell(0, 1, 1, 1), EditorRules.cells(table).get(field));
        assertEquals(2, table.prop("rows"));
    }

    @Test
    void insertionIndexFollowsTheLayoutAxis() {
        List<Rect> rects = List.of(new Rect(0, 0, 20, 10), new Rect(30, 0, 20, 10), new Rect(0, 20, 20, 10));
        assertEquals(0, EditorRules.insertionIndex("vertical", rects, 0, 2));
        assertEquals(3, EditorRules.insertionIndex("vertical", rects, 0, 40));
        assertEquals(1, EditorRules.insertionIndex("horizontal", rects, 20, 40));
        assertEquals(1, EditorRules.insertionIndex("flow", rects, 32, 5));
        assertEquals(2, EditorRules.insertionIndex("flow", rects, 60, 15));
        assertEquals(3, EditorRules.insertionIndex("tabs", rects, 0, 0));
    }

    @Test
    void treeRowsSplitIntoBeforeInsideAndAfter() {
        UiNode root = doc().root();
        UiNode panel = root.findById("abs");
        UiNode anchored = root.findById("anchored");
        UiNode label = root.findById("l");
        UiNode field = root.findById("t");

        EditorRules.Drop before = EditorRules.treeDrop(root, anchored, 0.1, List.of(field));
        assertSame(root, before.parent());
        assertEquals(1, before.index());
        EditorRules.Drop inside = EditorRules.treeDrop(root, anchored, 0.5, List.of(field));
        assertSame(anchored, inside.parent());
        assertEquals(1, inside.index());
        EditorRules.Drop after = EditorRules.treeDrop(root, label, 0.5, List.of(field));
        assertSame(anchored, after.parent());
        assertEquals(1, after.index());
        assertEquals(0, EditorRules.treeDrop(root, anchored, 0.1, List.of(panel)).index());
        assertNull(EditorRules.treeDrop(root, field, 0.5, List.of(field)));
    }

    @Test
    void propertiesOnlyShowForLayoutsThatUseThem() {
        assertFalse(EditorRules.panelUses("vertical", "columns"));
        assertTrue(EditorRules.panelUses("grid", "cellWidth"));
        assertFalse(EditorRules.panelUses("table", "cellWidth"));
        assertTrue(EditorRules.panelUses("table", "rowSizes"));
        assertFalse(EditorRules.panelUses("absolute", "gap"));
        assertFalse(EditorRules.panelUses("grid", "crossAlign"));
        assertTrue(EditorRules.panelUses("horizontal", "fillCross"));
        assertTrue(EditorRules.panelUses("absolute", "padding"));

        UiDocument doc = doc();
        assertTrue(EditorRules.showsCommon(doc, doc.root().findById("b"), "x"));
        assertFalse(EditorRules.showsCommon(doc, doc.root().findById("abs"), "y"));
        assertTrue(EditorRules.showsCommon(doc, doc.root().findById("abs"), "w"));
    }

    @Test
    void parentLayoutsComeFromTypeDefaultsAndProps() {
        UiDocument doc = doc();
        UiNode root = doc.root();
        assertEquals(EditorRules.ROOT, EditorRules.parentLayout(doc, root));
        assertEquals("vertical", EditorRules.parentLayout(doc, root.findById("abs")));
        assertEquals("absolute", EditorRules.parentLayout(doc, root.findById("b")));
        assertEquals("anchor", EditorRules.parentLayout(doc, root.findById("l")));
        assertEquals("form", EditorRules.parentLayout(doc, root.findById("t")));
        assertEquals("tabs", EditorRules.parentLayout(doc, root.findById("page")));
    }

    @Test
    void movingAndResizingFollowTheParentLayout() {
        UiDocument doc = doc();
        UiNode root = doc.root();
        UiNode button = root.findById("b");
        UiNode label = root.findById("l");
        UiNode field = root.findById("t");
        assertTrue(EditorRules.canMove(doc, button));
        assertTrue(EditorRules.canMove(doc, label));
        assertFalse(EditorRules.canMove(doc, root.findById("abs")));
        assertFalse(EditorRules.canResizeWidth(doc, field));
        assertTrue(EditorRules.canResizeHeight(doc, field));
        assertFalse(EditorRules.canResizeHeight(doc, root.findById("page")));

        assertArrayEquals(new int[]{4, 6}, EditorRules.position(doc, button));
        EditorRules.setPosition(doc, button, 10, 12);
        assertEquals(10, button.prop("x"));
        assertArrayEquals(new int[]{3, 0}, EditorRules.position(doc, label));
        EditorRules.setPosition(doc, label, 0, 5);
        assertFalse(label.layout().containsKey("offsetX"));
        assertEquals(5, label.layout().get("offsetY"));

        EditorRules.setSize(doc, button, 50, 20, true, true);
        assertEquals(50, button.prop("w"));
        EditorRules.setSize(doc, root.findById("abs"), 80, 30, false, true);
        assertEquals(30, root.findById("abs").layout().get("height"));
        assertFalse(root.findById("abs").layout().containsKey("width"));
        EditorRules.setSize(doc, root, 300, 150, true, true);
        assertEquals(300, doc.width());
        assertEquals(150, doc.height());
    }

    @Test
    void pathsRoundTripAndClampToTheNearestNode() {
        UiDocument doc = doc();
        UiNode button = doc.root().findById("b");
        List<Integer> path = EditorRules.pathOf(doc.root(), button);
        assertEquals(List.of(0, 0), path);
        assertSame(button, EditorRules.atPath(doc.root(), path));
        assertSame(doc.root().findById("page"), EditorRules.atPath(doc.root(), List.of(9, 9)));
        assertEquals("b1", EditorRules.uniqueId(doc.root(), "b"));
        assertEquals("abs1", EditorRules.uniqueId(doc.root(), "abs"));
    }

    @Test
    void historyMergesRepeatedEditsAndRestoresInOrder() {
        EditorHistory history = new EditorHistory();
        history.record(new EditorHistory.State("a", List.of()), "k");
        history.record(new EditorHistory.State("b", List.of()), "k");
        history.record(new EditorHistory.State("c", List.of()), null);
        EditorHistory.State back = history.undo(new EditorHistory.State("d", List.of()));
        assertEquals("c", back.json());
        assertEquals("a", history.undo(back).json());
        assertFalse(history.canUndo());
        assertEquals("c", history.redo(new EditorHistory.State("a", List.of())).json());
        assertTrue(history.canRedo());
    }

    @Test
    void historyKeepsTheWholeGroupSelection() {
        EditorHistory history = new EditorHistory();
        history.record(new EditorHistory.State("a", List.of(0), List.of(List.of(1), List.of(2))), null);
        EditorHistory.State back = history.undo(new EditorHistory.State("b", List.of()));
        assertEquals(List.of(0), back.selection());
        assertEquals(List.of(List.of(1), List.of(2)), back.group());
    }

    @Test
    void topLevelDropsNestedNodesAndTheRootInDocumentOrder() {
        UiDocument doc = doc();
        UiNode root = doc.root();
        UiNode abs = root.findById("abs");
        UiNode button = root.findById("b");
        UiNode form = root.findById("form");
        assertEquals(List.of(abs, form), EditorRules.topLevel(root, List.of(form, button, abs, root)));
        assertEquals(List.of(button), EditorRules.topLevel(root, List.of(button)));
    }

    @Test
    void selectAllTakesSiblingsOrTheRootsChildren() {
        UiDocument doc = doc();
        UiNode root = doc.root();
        assertEquals(root.children(), EditorRules.siblingsOf(root, root));
        assertEquals(root.children(), EditorRules.siblingsOf(root, null));
        assertEquals(root.children(), EditorRules.siblingsOf(root, root.findById("form")));
        assertEquals(List.of(root.findById("b")), EditorRules.siblingsOf(root, root.findById("b")));
    }

    @Test
    void groupsShiftTogetherAndStopAtTheEdges() {
        UiDocument doc = doc();
        UiNode root = doc.root();
        UiNode abs = root.findById("abs");
        UiNode anchored = root.findById("anchored");
        UiNode form = root.findById("form");
        UiNode tabs = root.findById("tabs");
        assertTrue(EditorRules.shiftAmongSiblings(root, List.of(anchored, form), 1));
        assertEquals(List.of(abs, tabs, anchored, form), root.children());
        assertFalse(EditorRules.shiftAmongSiblings(root, List.of(anchored, form), 1));
        assertTrue(EditorRules.shiftAmongSiblings(root, List.of(abs, form), -1));
        assertEquals(List.of(abs, tabs, form, anchored), root.children());
    }

    @Test
    void clipboardReadsOneNodeAGroupOrAWholeLayout() {
        UiDocument doc = doc();
        UiNode root = doc.root();
        UiNode form = root.findById("form");
        UiNode tabs = root.findById("tabs");

        JsonElement single = EditorRules.nodesToJson(List.of(form));
        assertTrue(single.isJsonObject());
        assertEquals("form", EditorRules.nodesFromJson(single).get(0).id());

        JsonElement group = EditorRules.nodesToJson(List.of(form, tabs));
        assertTrue(group.isJsonArray());
        assertEquals(List.of("form", "tabs"), EditorRules.nodesFromJson(group).stream().map(UiNode::id).toList());

        JsonElement layout = JsonParser.parseString(doc.toJsonString());
        assertEquals("window", EditorRules.nodesFromJson(layout).get(0).type());
        assertTrue(EditorRules.nodesFromJson(JsonParser.parseString("[{\"type\":\"label\"},3]")).isEmpty());
        assertTrue(EditorRules.nodesFromJson(JsonParser.parseString("\"text\"")).isEmpty());
    }

    private static UiNode table() {
        return new UiNode("panel").prop("layout", "table").prop("columns", 2).prop("rows", 2).prop("columnSizes", "auto, *")
                .child(new UiNode("label").id("a"))
                .child(new UiNode("label").id("b"))
                .child(new UiNode("label").id("c"));
    }

    @Test
    void cellsFollowTheSamePlacementAsTheLayout() {
        UiNode table = table();
        assertEquals(new Cell(1, 0, 1, 1), EditorRules.cells(table).get(table.findById("b")));
        assertEquals(new Cell(0, 1, 1, 1), EditorRules.cells(table).get(table.findById("c")));
        assertSame(table.findById("c"), EditorRules.occupant(table, 0, 1));
        assertNull(EditorRules.occupant(table, 1, 1));
        table.findById("b").prop("visible", false);
        assertEquals(new Cell(1, 0, 1, 1), EditorRules.cells(table).get(table.findById("c")));
    }

    @Test
    void movingToACellPinsEverythingAndSwapsSingleCells() {
        UiNode table = table();
        UiNode a = table.findById("a");
        UiNode b = table.findById("b");
        UiNode c = table.findById("c");
        assertEquals(EditorRules.CellMove.NONE, EditorRules.moveToCell(table, a, 0, 0));
        assertFalse(a.layout().containsKey("column"));
        assertEquals(EditorRules.CellMove.BLOCKED, EditorRules.moveToCell(table, a, 2, 0));

        assertEquals(EditorRules.CellMove.MOVED, EditorRules.moveToCell(table, a, 1, 1));
        assertEquals(new Cell(1, 1, 1, 1), EditorRules.cells(table).get(a));
        assertEquals(1, b.layout().get("column"));
        assertEquals(0, c.layout().get("column"));

        assertEquals(EditorRules.CellMove.SWAPPED, EditorRules.moveToCell(table, a, 1, 0));
        assertEquals(new Cell(1, 0, 1, 1), EditorRules.cells(table).get(a));
        assertEquals(new Cell(1, 1, 1, 1), EditorRules.cells(table).get(b));
    }

    @Test
    void spansClampToTheTableAndToOtherWidgets() {
        UiNode table = table();
        UiNode c = table.findById("c");
        assertArrayEquals(new int[]{2, 1}, EditorRules.clampSpan(table, c, 5, 5));
        EditorRules.setSpan(table, c, 2, 1);
        assertEquals(new Cell(0, 1, 2, 1), EditorRules.cells(table).get(c));
        assertEquals(true, c.layout().get("fill"));
        UiNode a = table.findById("a");
        assertArrayEquals(new int[]{1, 1}, EditorRules.clampSpan(table, a, 2, 2));
        assertEquals(EditorRules.CellMove.BLOCKED, EditorRules.moveToCell(table, a, 0, 1));
        EditorRules.setSpan(table, c, 1, 1);
        assertFalse(c.layout().containsKey("columnSpan"));
    }

    @Test
    void placingFillsFreeCellsFromTheTargetAndGrowsTheTable() {
        UiNode table = table();
        UiNode one = new UiNode("label");
        UiNode two = new UiNode("label");
        table.child(one).child(two);
        EditorRules.placeInCells(table, List.of(one, two), 1, 1);
        assertEquals(new Cell(1, 1, 1, 1), EditorRules.cells(table).get(one));
        assertEquals(new Cell(0, 2, 1, 1), EditorRules.cells(table).get(two));
        assertEquals(3, table.prop("rows"));
        EditorRules.clearCell(two);
        assertFalse(two.layout().containsKey("column"));
    }

    @Test
    void insertingATrackShiftsCellsWidensSpansAndKeepsSizes() {
        UiNode table = table();
        UiNode c = table.findById("c");
        EditorRules.setSpan(table, c, 2, 1);
        EditorRules.insertTrack(table, true, 1);
        assertEquals(3, table.prop("columns"));
        assertEquals("auto, auto, *", table.prop("columnSizes"));
        assertEquals(new Cell(2, 0, 1, 1), EditorRules.cells(table).get(table.findById("b")));
        assertEquals(new Cell(0, 1, 3, 1), EditorRules.cells(table).get(c));
        EditorRules.insertTrack(table, false, 0);
        assertEquals(3, table.prop("rows"));
        assertEquals(new Cell(0, 1, 1, 1), EditorRules.cells(table).get(table.findById("a")));
        assertFalse(table.props().containsKey("rowSizes"));
    }

    @Test
    void deletingATrackRemovesItsWidgetsAndNarrowsSpans() {
        UiNode table = table();
        UiNode b = table.findById("b");
        UiNode c = table.findById("c");
        EditorRules.setSpan(table, c, 2, 1);
        assertEquals(1, EditorRules.deleteTrack(table, true, 0));
        assertNull(table.findById("a"));
        assertEquals(1, table.prop("columns"));
        assertEquals("*", table.prop("columnSizes"));
        assertEquals(new Cell(0, 0, 1, 1), EditorRules.cells(table).get(b));
        assertEquals(new Cell(0, 1, 1, 1), EditorRules.cells(table).get(c));
        assertFalse(c.layout().containsKey("columnSpan"));
        assertEquals(-1, EditorRules.deleteTrack(table, true, 0));
        assertEquals(1, EditorRules.deleteTrack(table, false, 0));
        assertEquals(1, table.prop("rows"));
        assertEquals(new Cell(0, 0, 1, 1), EditorRules.cells(table).get(c));
    }

    @Test
    void trackSizesPadAndDropTrailingAuto() {
        UiNode table = table();
        assertEquals("auto", EditorRules.trackSize(table, false, 1));
        EditorRules.setTrackSize(table, false, 1, "40");
        assertEquals("auto, 40", table.prop("rowSizes"));
        EditorRules.setTrackSize(table, false, 1, "auto");
        assertFalse(table.props().containsKey("rowSizes"));
        UiNode grid = new UiNode("panel").prop("layout", "grid").prop("columns", 2).prop("rows", 2);
        EditorRules.setTrackSize(grid, true, 0, "*");
        assertFalse(grid.props().containsKey("columnSizes"));
    }

    @Test
    void newTablesDefaultToAFormShape() {
        UiNode two = new UiNode("panel");
        EditorRules.configureTable(two, 2, 3);
        assertEquals("auto, *", two.prop("columnSizes"));
        assertTrue(EditorRules.isCellContainer(two));
        UiNode three = new UiNode("panel");
        EditorRules.configureTable(three, 3, 1);
        assertEquals("*, *, *", three.prop("columnSizes"));
    }

    @Test
    void defaultsAreDroppedAndLabelsReadWell() {
        PropertySpec<?> gap = WidgetTypes.get("panel").property("gap");
        assertTrue(PropertyEditor.isDefault(gap, 0));
        assertTrue(PropertyEditor.isDefault(gap, 0.0));
        assertFalse(PropertyEditor.isDefault(gap, 2));
        assertTrue(PropertyEditor.isDefault(gap, ""));
        assertEquals("Max length", PropertyEditor.label("maxLength"));
        assertEquals("Offset X", PropertyEditor.label("offsetX"));
        assertEquals("W", PropertyEditor.label("w"));
    }
}
