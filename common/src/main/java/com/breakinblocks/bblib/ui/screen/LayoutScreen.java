package com.breakinblocks.bblib.ui.screen;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.doc.BuiltUi;
import com.breakinblocks.bblib.ui.doc.UiBuilder;
import com.breakinblocks.bblib.ui.doc.UiDocument;
import com.breakinblocks.bblib.ui.doc.UiLayouts;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.widget.FormWindow;
import com.breakinblocks.bblib.ui.widget.Label;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public class LayoutScreen extends BBScreen {
    private final ResourceLocation layoutId;
    @Nullable
    private UiDocument document;
    @Nullable
    private BuiltUi ui;

    public LayoutScreen(ResourceLocation layoutId, Component title, @Nullable Screen parent) {
        super(title, parent);
        this.layoutId = layoutId;
        closeWhenEmpty(true);
    }

    public LayoutScreen(UiDocument document, Component title, @Nullable Screen parent) {
        super(title, parent);
        this.layoutId = ResourceLocation.withDefaultNamespace("inline");
        this.document = document;
        closeWhenEmpty(true);
    }

    public ResourceLocation layoutId() {
        return layoutId;
    }

    @Nullable
    public BuiltUi ui() {
        return ui;
    }

    protected UiBuilder configure(UiBuilder builder) {
        return builder;
    }

    protected void onBuilt(BuiltUi ui) {
    }

    @Override
    protected void build(UiRoot root) {
        UiDocument doc = document != null ? document.copy() : UiLayouts.get(layoutId);
        if (doc == null) {
            root.add(new Label(Component.literal("Missing UI layout " + layoutId)).colorToken(ColorToken.NEGATIVE)).setPos(10, 10);
            return;
        }
        ui = configure(UiLayouts.builder(doc)).build();
        Widget built = ui.root();
        if (!doc.root().props().containsKey("w") && !doc.root().props().containsKey("h")) {
            built.setSize(Math.min(doc.width(), width - 10), Math.min(doc.height(), height - 10));
        }
        root.add(built);
        if (built instanceof FormWindow form) form.onAccept(this::close).onCancel(this::close);
        if (!doc.root().props().containsKey("x") && !doc.root().props().containsKey("y")) {
            built.setBounds(new Rect((width - built.width()) / 2, (height - built.height()) / 2, built.width(), built.height()));
        }
        onBuilt(ui);
    }

    @Override
    protected void onEscape() {
        if (ui != null && ui.root() instanceof FormWindow form) {
            form.cancel();
            return;
        }
        super.onEscape();
    }
}
