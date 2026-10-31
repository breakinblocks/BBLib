package com.breakinblocks.bblib.ui;

import com.breakinblocks.bblib.ui.widget.ListEditor;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

class ListEditorTest {
    private final List<String> items = new ArrayList<>(List.of("a", "b", "c"));
    private final List<String> selected = new ArrayList<>();
    private final AtomicInteger changes = new AtomicInteger();

    private ListEditor<String> editor() {
        return new ListEditor<>(items, Component::literal).onSelect(selected::add).onChange(changes::incrementAndGet);
    }

    @Test
    void addAppendsSelectsAndNotifies() {
        ListEditor<String> editor = editor().adder(() -> "d");
        editor.requestAdd();
        assertEquals(List.of("a", "b", "c", "d"), items);
        assertEquals("d", editor.selected());
        assertEquals(List.of("d"), selected);
        assertEquals(1, changes.get());
    }

    @Test
    void addPromptWaitsForTheCallback() {
        List<Consumer<String>> pending = new ArrayList<>();
        ListEditor<String> editor = editor().addPrompt(pending::add);
        editor.requestAdd();
        assertEquals(3, items.size());
        pending.get(0).accept("typed");
        assertEquals("typed", items.get(3));
        assertEquals("typed", editor.selected());
    }

    @Test
    void addIsDisabledWithoutAnAdder() {
        ListEditor<String> editor = editor();
        assertFalse(editor.addButton().isEnabled());
        editor.adder(() -> "x");
        assertTrue(editor.addButton().isEnabled());
    }

    @Test
    void removeSelectsTheNeighbourOrClears() {
        ListEditor<String> editor = editor();
        editor.listView().select(1);
        selected.clear();
        editor.requestRemove();
        assertEquals(List.of("a", "c"), items);
        assertEquals("c", editor.selected());
        editor.requestRemove();
        assertEquals("a", editor.selected());
        editor.requestRemove();
        assertTrue(items.isEmpty());
        assertNull(editor.selected());
        assertFalse(editor.removeButton().isEnabled());
        assertEquals(3, changes.get());
    }

    @Test
    void moveKeepsTheSelectionOnTheMovedItem() {
        ListEditor<String> editor = editor();
        editor.listView().select(0);
        assertFalse(editor.upButton().isEnabled());
        assertTrue(editor.downButton().isEnabled());
        editor.moveSelected(1);
        assertEquals(List.of("b", "a", "c"), items);
        assertEquals("a", editor.selected());
        editor.moveSelected(1);
        assertEquals(List.of("b", "c", "a"), items);
        assertFalse(editor.downButton().isEnabled());
        editor.moveSelected(1);
        assertEquals(List.of("b", "c", "a"), items);
        assertEquals(2, changes.get());
    }

    @Test
    void reorderingCanBeTurnedOff() {
        ListEditor<String> editor = editor().reorderable(false);
        assertFalse(editor.upButton().isVisible());
        assertFalse(editor.downButton().isVisible());
    }
}
