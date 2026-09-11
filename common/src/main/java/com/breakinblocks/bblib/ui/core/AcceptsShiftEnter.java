package com.breakinblocks.bblib.ui.core;

public interface AcceptsShiftEnter {
    default boolean acceptsOnShiftEnter() {
        return true;
    }

    void onShiftEnter();
}
