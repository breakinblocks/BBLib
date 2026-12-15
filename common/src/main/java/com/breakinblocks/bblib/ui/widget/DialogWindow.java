package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.core.EditSession;
import com.breakinblocks.bblib.ui.core.LayerOptions;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.geom.Insets;
import com.breakinblocks.bblib.ui.style.SurfaceKind;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public class DialogWindow extends FormWindow {
    public static final int DEFAULT_WIDTH = 220;

    private int dialogWidth = DEFAULT_WIDTH;
    @Nullable
    private Runnable onConfirm;
    @Nullable
    private Runnable onDismiss;
    @Nullable
    private EditSession session;

    public DialogWindow(Component title) {
        super(title);
        mainInset(Insets.all(6));
        chromeSurface(SurfaceKind.DIALOG);
        super.onAccept(() -> finish(true));
        super.onCancel(() -> finish(false));
    }

    public DialogWindow width(int width) {
        this.dialogWidth = Math.max(60, width);
        return this;
    }

    @Override
    public DialogWindow onAccept(Runnable action) {
        this.onConfirm = action;
        return this;
    }

    @Override
    public DialogWindow onCancel(Runnable action) {
        this.onDismiss = action;
        return this;
    }

    public boolean isOpen() {
        return session != null && !session.isFinished();
    }

    public int fittedHeight() {
        return effectiveTopHeight() + mainInset().vertical() + main().contentLength() + bottomHeight()
                + chromeInset() * 2 + padding().vertical();
    }

    public DialogWindow open(UiRoot root) {
        int w = Math.min(dialogWidth, Math.max(60, root.screenWidth() - 20));
        int h = Math.min(fittedHeight(), Math.max(40, root.screenHeight() - 20));
        setSize(w, h);
        root.centerOnScreen(this);
        session = EditSession.of(accepted -> {
            Runnable action = accepted ? onConfirm : onDismiss;
            if (action != null) action.run();
        });
        root.pushLayer(this, LayerOptions.modal().closeOnOutsideClick(false).session(session));
        return this;
    }

    private void finish(boolean accepted) {
        EditSession current = session;
        if (current == null) {
            Runnable action = accepted ? onConfirm : onDismiss;
            if (action != null) action.run();
            return;
        }
        UiRoot root = root();
        current.finish(accepted);
        if (root != null) root.removeLayer(this);
    }
}
