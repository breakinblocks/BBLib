package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.layout.LinearLayout;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public class ListEditor<T> extends Panel {
    public static final int BUTTON_HEIGHT = 14;
    public static final int ARROW_WIDTH = 16;

    private final List<T> items;
    private final ListView<T> list;
    private final Panel buttonBar;
    private final Button addButton;
    private final Button removeButton;
    private final Button upButton;
    private final Button downButton;
    @Nullable
    private Consumer<Consumer<T>> adder;
    @Nullable
    private Function<T, Component> removeQuestion;
    @Nullable
    private Runnable onChange;
    @Nullable
    private Consumer<T> onSelect;
    @Nullable
    private Consumer<T> onEdit;
    private boolean reorderable = true;

    public ListEditor(List<T> items, Function<T, Component> labeler) {
        this(items, ListView.simple(() -> items, labeler));
    }

    public ListEditor(List<T> items, ListView.RowRenderer<T> renderer) {
        this(items, new ListView<>(() -> items, renderer));
    }

    private ListEditor(List<T> items, ListView<T> view) {
        this.items = items;
        this.list = view;
        layout(LinearLayout.vertical(2).fillCross(true));
        list.onSelect(item -> {
            if (onSelect != null) onSelect.accept(item);
        });
        list.onDoubleClick((item, button) -> {
            if (onEdit != null && button == 0) onEdit.accept(item);
        });
        addButton = new Button(Component.translatable("gui.bblib.list.add"), this::requestAdd).enabledWhen(() -> adder != null);
        removeButton = new Button(Component.translatable("gui.bblib.list.remove"), this::requestRemove)
                .enabledWhen(() -> selected() != null);
        upButton = new Button(Component.literal("▲"), () -> moveSelected(-1)).enabledWhen(() -> selectedIndex() > 0)
                .tooltip(Component.translatable("gui.bblib.list.move_up"));
        downButton = new Button(Component.literal("▼"), () -> moveSelected(1))
                .enabledWhen(() -> selectedIndex() >= 0 && selectedIndex() < items.size() - 1)
                .tooltip(Component.translatable("gui.bblib.list.move_down"));
        upButton.visibleWhen(() -> reorderable);
        downButton.visibleWhen(() -> reorderable);
        buttonBar = new Panel().layout(LinearLayout.horizontal(2));
        buttonBar.add(addButton, LayoutData.weighted(1).height(BUTTON_HEIGHT));
        buttonBar.add(removeButton, LayoutData.weighted(1).height(BUTTON_HEIGHT));
        buttonBar.add(upButton, LayoutData.create().size(ARROW_WIDTH, BUTTON_HEIGHT));
        buttonBar.add(downButton, LayoutData.create().size(ARROW_WIDTH, BUTTON_HEIGHT));
        add(list, LayoutData.weighted(1));
        add(buttonBar, LayoutData.create().height(BUTTON_HEIGHT));
    }

    public ListEditor<T> adder(Supplier<T> factory) {
        this.adder = done -> done.accept(factory.get());
        return this;
    }

    public ListEditor<T> addPrompt(@Nullable Consumer<Consumer<T>> prompt) {
        this.adder = prompt;
        return this;
    }

    public ListEditor<T> confirmRemove(@Nullable Function<T, Component> question) {
        this.removeQuestion = question;
        return this;
    }

    public ListEditor<T> reorderable(boolean reorderable) {
        this.reorderable = reorderable;
        buttonBar.requestLayout();
        return this;
    }

    public ListEditor<T> onChange(@Nullable Runnable action) {
        this.onChange = action;
        return this;
    }

    public ListEditor<T> onSelect(@Nullable Consumer<T> action) {
        this.onSelect = action;
        return this;
    }

    public ListEditor<T> onEdit(@Nullable Consumer<T> action) {
        this.onEdit = action;
        return this;
    }

    public ListEditor<T> emptyText(Component text) {
        list.emptyText(text);
        return this;
    }

    public ListView<T> listView() {
        return list;
    }

    public Button addButton() {
        return addButton;
    }

    public Button removeButton() {
        return removeButton;
    }

    public Button upButton() {
        return upButton;
    }

    public Button downButton() {
        return downButton;
    }

    public List<T> items() {
        return Collections.unmodifiableList(items);
    }

    @Nullable
    public T selected() {
        return list.selectedItem();
    }

    public int selectedIndex() {
        T item = selected();
        return item == null ? -1 : items.indexOf(item);
    }

    public void requestAdd() {
        if (adder != null) adder.accept(this::addItem);
    }

    public void addItem(T item) {
        items.add(item);
        list.invalidateFilter();
        list.selectItem(item, true);
        changed();
    }

    public void requestRemove() {
        T item = selected();
        if (item == null) return;
        UiRoot root = root();
        if (removeQuestion == null || root == null) {
            removeItem(item);
            return;
        }
        Confirm.ask(root, Component.translatable("gui.bblib.list.remove_title"), removeQuestion.apply(item), () -> removeItem(item));
    }

    public void removeItem(T item) {
        int index = items.indexOf(item);
        if (index < 0) return;
        items.remove(index);
        list.invalidateFilter();
        if (items.isEmpty()) {
            list.clearSelection();
        } else {
            list.selectItem(items.get(Math.min(index, items.size() - 1)), true);
        }
        changed();
    }

    public void moveSelected(int delta) {
        int index = selectedIndex();
        int target = index + delta;
        if (index < 0 || target < 0 || target >= items.size()) return;
        T item = items.get(index);
        Collections.swap(items, index, target);
        list.invalidateFilter();
        list.selectItem(item);
        changed();
    }

    public void refresh() {
        list.invalidateFilter();
    }

    private void changed() {
        if (onChange != null) onChange.run();
    }
}
