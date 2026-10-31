package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.core.AcceptsShiftEnter;
import com.breakinblocks.bblib.ui.core.EditSession;
import com.breakinblocks.bblib.ui.core.LayerOptions;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.core.Validator;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.layout.LinearLayout;
import com.breakinblocks.bblib.ui.util.TextUtil;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

public class TextAreaOverlay extends Panel implements AcceptsShiftEnter {
    public static final int BUTTON_SIZE = 16;

    private final TextArea area;
    private final ScrollPanel scroll;
    @Nullable
    private EditSession session;
    @Nullable
    private Consumer<String> onAccept;

    public TextAreaOverlay(String initialText) {
        chrome(Chrome.PANEL);
        padding(1);
        area = new TextArea().escapeCancels(true);
        area.background(false);
        scroll = new ScrollPanel().padding(1);
        scroll.layout(LinearLayout.vertical(0));
        scroll.add(area, LayoutData.filled());
        add(scroll);
        List<Component> acceptTooltip = List.of(Component.translatable("gui.accept"), TextUtil.hotkey("Shift+Enter"));
        Button accept = new Button(Component.literal("✓"), this::accept).enabledWhen(area::isValid)
                .tooltip(() -> Validator.withError(acceptTooltip, area.validationError()));
        Button cancel = new Button(Component.literal("✗"), this::cancel)
                .tooltip(List.of(Component.translatable("gui.cancel"), TextUtil.hotkey("Esc")));
        add(accept.id("accept"));
        add(cancel.id("cancel"));
        setSize(200, defaultHeight());
        area.setValue(initialText);
    }

    public static int defaultHeight() {
        return (TextUtil.font().lineHeight + 1) * 4;
    }

    public TextAreaOverlay onAccept(Consumer<String> consumer) {
        this.onAccept = consumer;
        return this;
    }

    public TextArea area() {
        return area;
    }

    @Override
    protected void onLayout() {
        int inset = 2;
        Rect r = localRect();
        scroll.setBounds(new Rect(inset, inset, r.w() - inset * 2 - BUTTON_SIZE - 3, r.h() - inset * 2));
        area.setSize(scroll.contentRect().w(), area.preferredSize().h());
        find("accept").setBounds(new Rect(r.right() - inset - BUTTON_SIZE, inset, BUTTON_SIZE, BUTTON_SIZE));
        find("cancel").setBounds(new Rect(r.right() - inset - BUTTON_SIZE, inset + BUTTON_SIZE + 2, BUTTON_SIZE, BUTTON_SIZE));
    }

    @Override
    protected void onResized() {
        super.onResized();
        requestLayout();
    }

    public void open(UiRoot root, Rect bounds, EditSession session) {
        this.session = session;
        setBounds(bounds);
        root.pushLayer(this, LayerOptions.modal().scrim(false).session(session));
        area.requestFocus();
    }

    public void accept() {
        if (!area.isValid()) return;
        if (onAccept != null) onAccept.accept(area.value());
        if (session != null) session.accept();
        remove();
    }

    public void cancel() {
        if (session != null) session.cancel();
        remove();
    }

    private void remove() {
        UiRoot root = root();
        if (root != null) root.removeLayer(this);
    }

    @Override
    public void onShiftEnter() {
        accept();
    }
}
