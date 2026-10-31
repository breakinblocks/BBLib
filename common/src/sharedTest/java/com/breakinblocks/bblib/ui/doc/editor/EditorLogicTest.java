package com.breakinblocks.bblib.ui.doc.editor;

import com.breakinblocks.bblib.ui.doc.PropertySpec;
import com.breakinblocks.bblib.ui.doc.UiDocument;
import com.breakinblocks.bblib.ui.doc.UiNode;
import com.breakinblocks.bblib.ui.doc.WidgetTypes;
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
