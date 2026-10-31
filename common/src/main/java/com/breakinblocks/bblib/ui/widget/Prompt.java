package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.core.Validator;
import com.breakinblocks.bblib.ui.geom.Insets;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

public final class Prompt {
    public static final int SEARCH_THRESHOLD = 8;
    public static final int MAX_VISIBLE_ROWS = 8;
    public static final int ROW_HEIGHT = 12;

    private Prompt() {
    }

    public static DialogWindow text(UiRoot root, Component title, Component label, String initial, Consumer<String> onAccept) {
        return text(root, title, label, initial, null, onAccept);
    }

    public static DialogWindow text(UiRoot root, Component title, Component label, String initial,
                                    @Nullable Validator<String> validator, Consumer<String> onAccept) {
        DialogWindow dialog = new DialogWindow(title);
        TextField field = new TextField().maxLength(256).commitOnFocusLoss(false).validation(validator);
        field.setValue(initial == null ? "" : initial);
        field.onCommit(value -> dialog.accept());
        dialog.main().add(new FormRows().row(label, field), LayoutData.filled());
        dialog.onAccept(() -> onAccept.accept(field.value()));
        dialog.open(root);
        field.requestFocus();
        field.selectAll();
        return dialog;
    }

    public static <T> DialogWindow choose(UiRoot root, Component title, List<T> options, Function<T, Component> labeler,
                                          Consumer<T> onAccept) {
        return choose(root, title, options, labeler, null, onAccept);
    }

    public static <T> DialogWindow choose(UiRoot root, Component title, List<T> options, Function<T, Component> labeler,
                                          @Nullable T initial, Consumer<T> onAccept) {
        DialogWindow dialog = new DialogWindow(title);
        String[] query = {""};
        ListView<T> list = ListView.simple(() -> options, labeler).rowHeight(ROW_HEIGHT)
                .filter(option -> labeler.apply(option).getString().toLowerCase(Locale.ROOT).contains(query[0]));
        list.onDoubleClick((option, button) -> {
            list.selectItem(option);
            dialog.accept();
        });
        if (options.size() > SEARCH_THRESHOLD) {
            SearchBox search = new SearchBox().onSearch(text -> {
                query[0] = text.toLowerCase(Locale.ROOT);
                list.invalidateFilter();
            });
            dialog.main().add(search, LayoutData.filled().height(14).margin(new Insets(0, 0, 0, 4)));
        }
        int rows = Math.max(1, Math.min(MAX_VISIBLE_ROWS, options.size()));
        dialog.main().add(list, LayoutData.filled().height(rows * ROW_HEIGHT + 2));
        if (initial != null) list.selectItem(initial);
        dialog.validWhen(() -> list.selectedItem() != null);
        dialog.onAccept(() -> {
            T selected = list.selectedItem();
            if (selected != null) onAccept.accept(selected);
        });
        return dialog.open(root);
    }
}
