package com.breakinblocks.bblib.ui.core;

import com.mojang.blaze3d.platform.cursor.CursorTypes;

public enum CursorType {
    DEFAULT,
    ARROW,
    IBEAM,
    CROSSHAIR,
    HAND,
    HRESIZE,
    VRESIZE;

    public com.mojang.blaze3d.platform.cursor.CursorType systemCursor() {
        return switch (this) {
            case DEFAULT -> com.mojang.blaze3d.platform.cursor.CursorType.DEFAULT;
            case ARROW -> CursorTypes.ARROW;
            case IBEAM -> CursorTypes.IBEAM;
            case CROSSHAIR -> CursorTypes.CROSSHAIR;
            case HAND -> CursorTypes.POINTING_HAND;
            case HRESIZE -> CursorTypes.RESIZE_EW;
            case VRESIZE -> CursorTypes.RESIZE_NS;
        };
    }
}
