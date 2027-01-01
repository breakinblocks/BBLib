package com.breakinblocks.bblib.ui.render;

import com.breakinblocks.bblib.ui.color.Themes;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.widget.Badge;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextOverflowTest {
    private static final Component LONG = Component.literal("Press twenty thousand");

    private static UiGraphics graphics() {
        Font font = new Font(null, false) {
            @Override
            public int width(String text) {
                return text.length() * 6;
            }

            @Override
            public int width(FormattedText text) {
                return Mth.ceil(getSplitter().stringWidth(text));
            }

            @Override
            public StringSplitter getSplitter() {
                return new StringSplitter((codepoint, style) -> style.isBold() ? 7 : 6);
            }

            @Override
            public int width(FormattedCharSequence text) {
                throw new UnsupportedOperationException();
            }
        };
        return new UiGraphics(null, new PoseStack(), font, Themes.DARK, 5, 5, 0f);
    }

    private static class TestBadge extends Badge {
        TestBadge(Component text) {
            super(text);
        }

        List<Component> tip() {
            return resolveTooltip();
        }
    }

    private static TestBadge badge(Component text, int width) {
        TestBadge badge = new TestBadge(text);
        badge.setBounds(new Rect(0, 0, width, 15));
        badge.alpha(0f);
        badge.setHovered(true);
        return badge;
    }

    @Test
    void hoveringAShortenedBadgeShowsItsFullText() {
        UiGraphics g = graphics();
        TestBadge badge = badge(LONG, 40);
        badge.render(g);
        assertTrue(g.hasTooltip());
        assertEquals(List.of(LONG), badge.tip());
    }

    @Test
    void aBadgeThatFitsHasNoTooltip() {
        UiGraphics g = graphics();
        badge(Component.literal("Wash"), 40).render(g);
        assertFalse(g.hasTooltip());
    }

    @Test
    void theCallersTooltipWins() {
        Component own = Component.literal("own");
        UiGraphics g = graphics();
        TestBadge lines = badge(LONG, 40);
        lines.tooltip(own);
        lines.render(g);
        assertEquals(List.of(own), lines.tip());

        int[] calls = {0};
        UiGraphics other = graphics();
        TestBadge renderer = badge(LONG, 40);
        renderer.tooltip(List.of());
        renderer.tooltipRenderer(x -> calls[0]++);
        renderer.render(other);
        assertEquals(1, calls[0]);
        assertFalse(other.hasTooltip());
    }

    @Test
    void tinyBadgesWithAnIconRender() {
        for (int width = 0; width <= 20; width++) badge(LONG, width).icon(Icons.CHECK).render(graphics());
    }

    @Test
    void shortenedTextNeverExceedsItsSpace() {
        UiGraphics g = graphics();
        Component bold = LONG.copy().withStyle(ChatFormatting.BOLD);
        Component codes = Component.literal("\u00a7l" + "W".repeat(30));
        for (Component text : List.of(LONG, bold, codes)) {
            for (int width = 0; width <= 200; width++) {
                assertTrue(g.textWidth(g.shorten(text, width)) <= width, "width " + width);
            }
            assertSame(text, g.shorten(text, 1000));
        }
        assertEquals("Press...", g.shorten(LONG, 48).getString());
    }

    @Test
    void shorteningKeepsTheStyleOfEachPart() {
        Component text = Component.literal("ab").withStyle(ChatFormatting.RED)
                .append(Component.literal("cdefghij").withStyle(ChatFormatting.BLUE));
        List<String> parts = new ArrayList<>();
        graphics().shorten(text, 42).visit((style, part) -> {
            parts.add(part + " " + style.getColor());
            return Optional.empty();
        }, Style.EMPTY);
        assertEquals(List.of("ab red", "cd blue", "... red"), parts);
    }
}
