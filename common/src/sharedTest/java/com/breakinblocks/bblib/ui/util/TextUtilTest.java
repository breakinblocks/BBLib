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
    void shorteningALargeLabelKeepsWholeScreenPixels() {
        for (int s = 101; s <= 300; s++) {
            for (int p = 100; p <= 600; p += 5) {
                float scale = s / 100f;
                float physical = p / 100f;
                float chosen = TextUtil.shortenedScale(scale, physical);
                float pixels = chosen * physical;
                boolean possible = Math.floor(s * p / 10000d) * 100 / p >= 0.6;
                if (possible) assertEquals(Math.round(pixels), pixels, 1.0e-4f, scale + " at " + physical);
                else assertEquals(scale, chosen, 0f);
                assertTrue(chosen >= TextUtil.MIN_READABLE_SCALE && chosen <= scale, scale + " at " + physical);
            }
        }
    }

    @Test
    void shorteningKeepsTheSizeTheCallerChose() {
        assertEquals(1f, TextUtil.shortenedScale(1f, 2f), 0f);
        assertEquals(0.75f, TextUtil.shortenedScale(0.75f, 2f), 0f);
        assertEquals(1f, TextUtil.shortenedScale(2f, 0f), 0f);
    }

    @Test
    void crispScaleNeverExceedsWhatFits() {
        assertTrue(TextUtil.crispScale(12000f / 12001f, 1) * 12001 <= 12000);
        assertEquals(1f, TextUtil.crispScale(1f, 0), 0f);
    }
}
