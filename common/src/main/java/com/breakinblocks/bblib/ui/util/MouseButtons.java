package com.breakinblocks.bblib.ui.util;

import com.mojang.blaze3d.platform.InputConstants;

public final class MouseButtons {
    public static final int LEFT = 0;
    public static final int RIGHT = 1;
    public static final int MIDDLE = 2;

    private MouseButtons() {
    }

    public static int fromInput(int button) {
        return switch (button) {
            case InputConstants.MOUSE_BUTTON_LEFT -> LEFT;
            case InputConstants.MOUSE_BUTTON_RIGHT -> RIGHT;
            case InputConstants.MOUSE_BUTTON_MIDDLE -> MIDDLE;
            default -> button - 1;
        };
    }
}
