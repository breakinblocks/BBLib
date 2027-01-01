package com.breakinblocks.bblib.ui.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
        for (int height = 0; height <= 30; height += 2) {
            assertEquals(height / 2 - 4, TextUtil.centerY(height), "height " + height);
        }
    }

    @Test
    void crispScaleOnlyUsesWholeScreenPixels() {
        assertEquals(0.5f, TextUtil.crispScale(0.88f, 2), 1.0e-5f);
        assertEquals(2f / 3f, TextUtil.crispScale(0.88f, 3), 1.0e-5f);
        assertEquals(0.75f, TextUtil.crispScale(0.88f, 4), 1.0e-5f);
        assertEquals(1f, TextUtil.crispScale(1f, 3), 1.0e-5f);
        assertEquals(1.5f, TextUtil.crispScale(1.6f, 2), 1.0e-5f);
        assertEquals(4f / 9f, TextUtil.crispScale(0.8f, 2.25f), 1.0e-5f);
        assertEquals(1f / 3f, TextUtil.crispScale(1f / 3f, 3), 1.0e-5f);
    }

    @Test
    void nearestCrispScaleDrawsWholeScreenPixels() {
        for (float physical : new float[] {0.5f, 0.9f, 1.8f, 2f, 2.25f, 3f}) {
            float pixels = TextUtil.nearestCrispScale(physical) * physical;
            assertEquals(Math.max(1, Math.round(physical)), pixels, 1.0e-5f);
        }
        assertEquals(1f, TextUtil.nearestCrispScale(0), 0f);
    }

    @Test
    void crispScaleNeverExceedsWhatFits() {
        assertTrue(TextUtil.crispScale(12000f / 12001f, 1) * 12001 <= 12000);
        assertEquals(1f, TextUtil.crispScale(1f, 0), 0f);
    }
}
