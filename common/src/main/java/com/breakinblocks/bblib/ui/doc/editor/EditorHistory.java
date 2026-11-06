package com.breakinblocks.bblib.ui.doc.editor;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

public final class EditorHistory {
    public record State(String json, List<Integer> selection, List<List<Integer>> group) {
        public State(String json, List<Integer> selection) {
            this(json, selection, List.of());
        }
    }

    private static final int LIMIT = 200;

    private final Deque<State> undo = new ArrayDeque<>();
    private final Deque<State> redo = new ArrayDeque<>();
    @Nullable
    private String lastKey;

    public void record(State before, @Nullable String key) {
        if (key != null && key.equals(lastKey)) return;
        if (!undo.isEmpty() && Objects.equals(undo.peek().json(), before.json()) && key == null) return;
        undo.push(before);
        while (undo.size() > LIMIT) undo.removeLast();
        redo.clear();
        lastKey = key;
    }

    public void breakMerge() {
        lastKey = null;
    }

    public boolean canUndo() {
        return !undo.isEmpty();
    }

    public boolean canRedo() {
        return !redo.isEmpty();
    }

    @Nullable
    public State undo(State current) {
        lastKey = null;
        if (undo.isEmpty()) return null;
        redo.push(current);
        return undo.pop();
    }

    @Nullable
    public State redo(State current) {
        lastKey = null;
        if (redo.isEmpty()) return null;
        undo.push(current);
        return redo.pop();
    }

    public void clear() {
        undo.clear();
        redo.clear();
        lastKey = null;
    }
}
