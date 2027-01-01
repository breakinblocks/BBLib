package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.AcceptsShiftEnter;
import com.breakinblocks.bblib.ui.core.Committable;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.Validatable;
import com.breakinblocks.bblib.ui.core.Validator;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Align;
import com.breakinblocks.bblib.ui.geom.Insets;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.layout.LinearLayout;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.util.TextUtil;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public class FormWindow extends Panel implements AcceptsShiftEnter, Validatable {
    public static final int BOTTOM_HEIGHT = 25;
    public static final int DEFAULT_TOP_HEIGHT = 20;

    private final Panel top;
    private final ScrollPanel main;
    private final Panel bottom;
    private final Button acceptButton;
    private final Button cancelButton;
    private final Button closeButton;
    private final SearchBox searchBox;
    private final Label titleLabel;
    private int topHeight = DEFAULT_TOP_HEIGHT;
    private boolean showBottom = true;
    private boolean showClose;
    private boolean showSearch;
    private Insets mainInset = Insets.NONE;
    @Nullable
    private Runnable onAccept;
    @Nullable
    private Runnable onCancel;
    @Nullable
    private Validator<FormWindow> check;
    private boolean validateFields = true;
    private boolean showValidationMessage = true;
    private boolean validating;
    private boolean accepting;
    private boolean built;

    public FormWindow(Component title) {
        chrome(Chrome.WINDOW);
        padding(0);
        top = new Panel();
        titleLabel = new Label(title).title().shadow(true);
        top.add(titleLabel);
        searchBox = new SearchBox();
        searchBox.setVisible(false);
        top.add(searchBox);
        closeButton = new Button(Component.literal("x"), this::cancel).flat(true)
                .tooltip(List.of(Component.translatable("gui.close"), TextUtil.hotkey("Esc")));
        closeButton.setVisible(false);
        top.add(closeButton);
        main = new ScrollPanel().reserveBarSpace(ScrollPanel.ReservePolicy.WHEN_SCROLLABLE);
        main.layout(LinearLayout.vertical(0));
        bottom = new Panel().layout(LinearLayout.horizontal(4).mainAlign(Align.END).crossAlign(Align.CENTER)).padding(Insets.symmetric(4, 0));
        List<Component> acceptTooltip = List.of(TextUtil.hotkey("Shift+Enter"));
        acceptButton = new Button(Component.translatable("gui.accept"), this::accept).enabledWhen(this::isValid)
                .tooltip(() -> Validator.withError(acceptTooltip, validationError()));
        cancelButton = new Button(Component.translatable("gui.cancel"), this::cancel)
                .tooltip(List.of(TextUtil.hotkey("Esc")));
        bottom.add(acceptButton, LayoutData.create().size(60, 16));
        bottom.add(cancelButton, LayoutData.create().size(60, 16));
        add(top);
        add(main);
        add(bottom);
        built = true;
    }

    @Override
    public <T extends Widget> T add(T child) {
        if (!built) return super.add(child);
        return main.add(child);
    }

    public Panel top() {
        return top;
    }

    public ScrollPanel main() {
        return main;
    }

    public Panel bottom() {
        return bottom;
    }

    public Button acceptButton() {
        return acceptButton;
    }

    public Button cancelButton() {
        return cancelButton;
    }

    public Label titleLabel() {
        return titleLabel;
    }

    public SearchBox searchBox() {
        return searchBox;
    }

    public FormWindow title(Component title) {
        titleLabel.text(title);
        return this;
    }

    public FormWindow topHeight(int height) {
        this.topHeight = height;
        requestLayout();
        return this;
    }

    public int topHeight() {
        return topHeight;
    }

    public FormWindow showBottom(boolean show) {
        this.showBottom = show;
        bottom.setVisible(show);
        requestLayout();
        return this;
    }

    public FormWindow showCloseButton(boolean show) {
        this.showClose = show;
        closeButton.setVisible(show);
        requestLayout();
        return this;
    }

    public FormWindow searchBox(boolean show) {
        this.showSearch = show;
        searchBox.setVisible(show);
        if (show) {
            searchBox.requestFocus();
        }
        requestLayout();
        return this;
    }

    public boolean hasSearchBox() {
        return showSearch;
    }

    public FormWindow mainInset(Insets inset) {
        this.mainInset = inset;
        requestLayout();
        return this;
    }

    public Insets mainInset() {
        return mainInset;
    }

    public FormWindow onAccept(Runnable action) {
        this.onAccept = action;
        return this;
    }

    public FormWindow onCancel(Runnable action) {
        this.onCancel = action;
        return this;
    }

    public FormWindow validWhen(@Nullable BooleanSupplier condition) {
        this.check = condition == null ? null : form -> condition.getAsBoolean() ? null : Component.empty();
        return this;
    }

    public FormWindow validWhen(BooleanSupplier condition, Component message) {
        this.check = form -> condition.getAsBoolean() ? null : message;
        return this;
    }

    public FormWindow validation(@Nullable Supplier<Component> check) {
        this.check = check == null ? null : form -> check.get();
        return this;
    }

    public FormWindow validateFields(boolean validate) {
        this.validateFields = validate;
        return this;
    }

    public boolean validatesFields() {
        return validateFields;
    }

    public FormWindow showValidationMessage(boolean show) {
        this.showValidationMessage = show;
        return this;
    }

    public List<Widget> invalidFields() {
        if (validating) return List.of();
        validating = true;
        try {
            return new ArrayList<>(collectInvalid().keySet());
        } finally {
            validating = false;
        }
    }

    private Map<Widget, Component> collectInvalid() {
        Map<Widget, Component> out = new LinkedHashMap<>();
        for (Widget child : children()) {
            collectInvalid(child, out);
        }
        return out;
    }

    private static void collectInvalid(Widget widget, Map<Widget, Component> out) {
        if (!widget.isVisible() || !widget.isEnabled()) return;
        if (widget instanceof Validatable validatable) {
            Component error = Validator.check(w -> {
                Component reported = validatable.validationError();
                return reported != null || validatable.isValid() ? reported : Component.empty();
            }, widget);
            if (error != null) out.put(widget, error);
            return;
        }
        if (widget instanceof Panel panel) {
            for (Widget child : panel.children()) {
                collectInvalid(child, out);
            }
        }
    }

    @Override
    @Nullable
    public Component validationError() {
        if (validating) return null;
        validating = true;
        try {
            Component fallback = null;
            if (validateFields) {
                for (Component error : collectInvalid().values()) {
                    if (Validator.hasMessage(error)) return error;
                    if (fallback == null) fallback = error;
                }
            }
            Component error = Validator.check(check, this);
            return error != null ? error : fallback;
        } finally {
            validating = false;
        }
    }

    public void accept() {
        if (accepting) return;
        accepting = true;
        try {
            commitFields();
            if (!isValid()) {
                focusFirstInvalid();
                return;
            }
            if (onAccept != null) onAccept.run();
        } finally {
            accepting = false;
        }
    }

    private void commitFields() {
        forEachDescendant(w -> {
            if (w instanceof Committable field) field.commitIfDirty();
        });
    }

    private void focusFirstInvalid() {
        if (!validateFields) return;
        for (Widget field : invalidFields()) {
            if (!field.isFocusable()) continue;
            field.requestFocus();
            reveal(field);
            return;
        }
    }

    private void reveal(Widget widget) {
        int x = widget.x();
        int y = widget.y();
        Panel p = widget.parent();
        while (p != null && p != main) {
            x = p.childToLocalX(x) + p.x();
            y = p.childToLocalY(y) + p.y();
            p = p.parent();
        }
        if (p == main) main.reveal(new Rect(x, y, widget.width(), widget.height()));
    }

    public void cancel() {
        if (onCancel != null) onCancel.run();
    }

    @Override
    public void onShiftEnter() {
        accept();
    }

    public int bottomHeight() {
        return showBottom ? BOTTOM_HEIGHT : 0;
    }

    public int effectiveTopHeight() {
        return topHeight + (showSearch ? 16 : 0);
    }

    @Override
    protected void onLayout() {
        Size size = contentSize();
        Rect c = new Rect(0, 0, size.w(), size.h());
        int th = effectiveTopHeight();
        int bh = bottomHeight();
        top.setBounds(new Rect(c.x(), c.y(), c.w(), th));
        main.setBounds(new Rect(c.x() + mainInset.left(), c.y() + th + mainInset.top(),
                c.w() - mainInset.horizontal(), c.h() - th - bh - mainInset.vertical()));
        bottom.setBounds(new Rect(c.x(), c.bottom() - bh, c.w(), bh));
        int closeSize = 12;
        int titleY = TextUtil.centerY(topHeight);
        titleLabel.setBounds(new Rect(4, titleY, top.width() - 8 - (showClose ? closeSize + 2 : 0), 10));
        closeButton.setBounds(new Rect(top.width() - closeSize - 3, (topHeight - closeSize) / 2, closeSize, closeSize));
        searchBox.setBounds(new Rect(4, topHeight, top.width() - 8, 14));
        layoutTop(top);
    }

    protected void layoutTop(Panel top) {
    }

    @Override
    protected void onResized() {
        super.onResized();
        requestLayout();
    }

    @Override
    protected void paintBackground(UiGraphics g) {
        super.paintBackground(g);
        Rect c = contentRect();
        int th = effectiveTopHeight();
        g.fill(c.x(), c.y() + th - 1, c.right(), c.y() + th, g.color(ColorToken.BORDER_SOFT));
        if (showBottom) {
            int by = c.bottom() - bottomHeight();
            g.fill(c.x(), by, c.right(), by + 1, g.color(ColorToken.BORDER_SOFT));
        }
    }

    @Override
    protected void paintForeground(UiGraphics g) {
        super.paintForeground(g);
        if (!showBottom || !showValidationMessage) return;
        Component error = validationError();
        if (!Validator.hasMessage(error)) return;
        Rect c = contentRect();
        int left = c.x() + 4;
        int right = c.right();
        for (Widget child : bottom.children()) {
            if (child.isVisible()) right = Math.min(right, bottom.x() + bottom.childToLocalX(child.x()));
        }
        int maxWidth = right - 4 - left;
        if (maxWidth < 12) return;
        int by = c.bottom() - bottomHeight();
        g.text(g.fit(error, maxWidth), left, by + (bottomHeight() - 8) / 2 + 1, g.color(ColorToken.NEGATIVE), g.theme().textShadow());
    }
}
