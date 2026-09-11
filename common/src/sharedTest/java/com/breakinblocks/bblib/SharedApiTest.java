package com.breakinblocks.bblib;

import com.breakinblocks.bblib.net.PayloadContext;
import com.breakinblocks.bblib.net.UiActionPayload;
import com.breakinblocks.bblib.text.LinkText;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.ClickEvent;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class SharedApiTest {
    @Test void colorListenersWorkBeforeAndAfterInitialization() {
        var early = net.minecraft.network.chat.TextColor.fromRgb(0x123456);
        var late = net.minecraft.network.chat.TextColor.fromRgb(0x654321);
        com.breakinblocks.bblib.text.RegisterTextColorsEvent.registerListener(event -> event.register("test:early", early));
        new com.breakinblocks.bblib.text.RegisterTextColorsEvent(new java.util.HashMap<>()).post();
        com.breakinblocks.bblib.text.RegisterTextColorsEvent.registerListener(event -> event.register("test:late", late));
        assertSame(early, com.breakinblocks.bblib.text.TextColors.get("test:early"));
        assertSame(late, com.breakinblocks.bblib.text.TextColors.get("test:late"));
    }

    @Test void payloadContextUsesTheReceivingThreadExecutor() {
        List<Runnable> queue = new ArrayList<>();
        boolean[] ran = {false};
        new PayloadContext(null, queue::add).enqueueWork(() -> ran[0] = true);
        assertFalse(ran[0]);
        assertEquals(1, queue.size());
        queue.removeFirst().run();
        assertTrue(ran[0]);
    }

    @Test void menuActionWireFormatPreservesContainerAndUnicodeText() {
        var original = new UiActionPayload(17, -42, Integer.MAX_VALUE, "value: \u2603");
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            UiActionPayload.STREAM_CODEC.encode(buffer, original);
            assertEquals(original, UiActionPayload.STREAM_CODEC.decode(buffer));
            assertFalse(buffer.isReadable());
        } finally {
            buffer.release();
        }
    }

    @Test void malformedUrlsRemainReadableText() {
        var text = "See https://example.org/a|b";
        var result = assertDoesNotThrow(() -> LinkText.withLinks(text));
        assertEquals(text, result.getString());
        assertTrue(result.getSiblings().stream().allMatch(part -> part.getStyle().getClickEvent() == null));
    }

    @Test void linkFormattingPreservesTextAndKeepsPunctuationOutsideLinks() {
        String text = "See https://example.org/a, then www.example.org.";
        var result = LinkText.withLinks(text);
        assertEquals(text, result.getString());
        var links = result.getSiblings().stream().map(part -> part.getStyle().getClickEvent())
                .filter(java.util.Objects::nonNull).toList();
        assertEquals(2, links.size());
        assertInstanceOf(ClickEvent.OpenUrl.class, links.getFirst());
        assertEquals("https://example.org/a", ((ClickEvent.OpenUrl) links.getFirst()).uri().toString());
        assertEquals("https://www.example.org", ((ClickEvent.OpenUrl) links.getLast()).uri().toString());
    }
}
