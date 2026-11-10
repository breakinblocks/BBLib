package com.breakinblocks.bblib.ui;

import com.breakinblocks.bblib.ui.util.TextLinks;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TextLinksTest {
    @Test
    void parseAddsHttpsToBareWwwAndRejectsJunk() {
        assertEquals("https://www.example.com", TextLinks.parse("www.example.com").toString());
        assertEquals("https://example.com/a?b=c", TextLinks.parse(" https://example.com/a?b=c ").toString());
        assertNull(TextLinks.parse("not a url"));
        assertNull(TextLinks.parse(""));
        assertNull(TextLinks.parse(null));
    }

    @Test
    void invalidUrlsLeaveThePlainLabel() {
        Component link = TextLinks.link("Broken", "no scheme here");
        assertEquals("Broken", link.getString());
        assertNull(link.getStyle().getClickEvent());
        assertFalse(link.getStyle().isUnderlined());
    }

    @Test
    void linksCarryAnOpenUrlClickAndShowTheUrlAsTooltip() {
        Component link = TextLinks.link("Docs", "https://example.com");
        assertTrue(TextLinks.isLink(link.getStyle()));
        assertEquals(ClickEvent.Action.OPEN_URL, link.getStyle().getClickEvent().getAction());
        assertEquals("https://example.com", TextLinks.tooltip(link.getStyle()).getString());
        assertFalse(TextLinks.isLink(Component.literal("plain").getStyle()));
    }
}
