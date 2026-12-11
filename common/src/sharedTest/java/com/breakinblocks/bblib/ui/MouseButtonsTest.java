package com.breakinblocks.bblib.ui;

import com.breakinblocks.bblib.ui.util.MouseButtons;
import com.mojang.blaze3d.platform.InputConstants;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MouseButtonsTest {
    @Test void inputButtonsMapToWidgetButtons() {
        assertEquals(MouseButtons.LEFT, MouseButtons.fromInput(InputConstants.MOUSE_BUTTON_LEFT));
        assertEquals(MouseButtons.RIGHT, MouseButtons.fromInput(InputConstants.MOUSE_BUTTON_RIGHT));
        assertEquals(MouseButtons.MIDDLE, MouseButtons.fromInput(InputConstants.MOUSE_BUTTON_MIDDLE));
        assertEquals(3, MouseButtons.fromInput(InputConstants.MOUSE_BUTTON_4));
        assertEquals(4, MouseButtons.fromInput(InputConstants.MOUSE_BUTTON_5));
    }
}
