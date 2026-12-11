package com.breakinblocks.bblib.ui.screen;

import com.breakinblocks.bblib.ui.core.CursorType;
import com.breakinblocks.bblib.ui.core.UiRoot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.EnumMap;
import java.util.Map;

public final class BBLibCursor {
    private static final Map<CursorType, Long> CURSORS = new EnumMap<>(CursorType.class);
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
        Minecraft mc = Minecraft.getInstance();
        long window = mc.getWindow().handle();
        long cursor = CURSORS.computeIfAbsent(type, t -> GLFW.glfwCreateStandardCursor(t.glfwShape()));
        GLFW.glfwSetCursor(window, cursor);
        applied = type;
    }

    public static void reset() {
        if (applied == null) return;
        Minecraft mc = Minecraft.getInstance();
        GLFW.glfwSetCursor(mc.getWindow().handle(), 0L);
        applied = null;
    }
}
