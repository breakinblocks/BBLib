package com.breakinblocks.bblib.ui.screen;

import com.breakinblocks.bblib.ui.core.CursorType;
import com.breakinblocks.bblib.ui.core.UiRoot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

public final class BBLibCursor {
    @Nullable
    private static CursorType applied;

    private BBLibCursor() {
    }

    @Nullable
    public static UiRoot rootOf(@Nullable Screen screen) {
        if (screen instanceof BBScreen bb) return bb.root();
        if (screen instanceof BBContainerScreen<?> container) return container.root();
        return null;
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        UiRoot root = rootOf(mc.gui.screen());
        CursorType requested = root == null ? null : root.requestedCursor();
        if (requested == null || requested == CursorType.DEFAULT) {
            reset();
            return;
        }
        apply(requested);
    }

    public static void apply(CursorType type) {
        if (applied == type) return;
        type.systemCursor().select();
        applied = type;
    }

    public static void reset() {
        if (applied == null) return;
        com.mojang.blaze3d.platform.cursor.CursorType.DEFAULT.select();
        applied = null;
    }
}
