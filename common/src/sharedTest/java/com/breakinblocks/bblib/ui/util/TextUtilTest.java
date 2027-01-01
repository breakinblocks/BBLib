package com.breakinblocks.bblib.ui.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TextUtilTest {
    @Test
    void centredCapitalsLeaveEqualSpaceInOddHeights() {
        for (int height = 9; height <= 31; height += 2) {
            int above = TextUtil.centerY(height);
            assertEquals(above, height - TextUtil.CAP_HEIGHT - above, "height " + height);
        }
    }

    @Test
    void evenHeightsKeepTheirPosition() {
        for (int height = 8; height <= 30; height += 2) {
            assertEquals((height - 8) / 2, TextUtil.centerY(height), "height " + height);
        }
    }

    @Test
    void crispScaleOnlyUsesWholeScreenPixels() {
        assertEquals(0.5f, TextUtil.crispScale(0.88f, 2), 1.0e-5f);
        assertEquals(2f / 3f, TextUtil.crispScale(0.88f, 3), 1.0e-5f);
        assertEquals(0.75f, TextUtil.crispScale(0.88f, 4), 1.0e-5f);
        assertEquals(1f, TextUtil.crispScale(1f, 3), 1.0e-5f);
        assertEquals(1.5f, TextUtil.crispScale(1.6f, 2), 1.0e-5f);
    }
}
