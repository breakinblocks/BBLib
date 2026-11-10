package com.breakinblocks.bblib.ui.util;

import com.breakinblocks.bblib.client.ClientUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

import java.net.URI;

public final class TextLinks {
    private TextLinks() {
    }

    public static MutableComponent link(Component label, String url) {
        MutableComponent link = label.copy();
        URI uri = parse(url);
        if (uri == null) return link;
        return link.withStyle(style -> style.withUnderlined(true).withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, uri.toString())));
    }

    public static MutableComponent link(String label, String url) {
        return link(Component.literal(label), url);
    }

    @Nullable
    public static URI parse(String url) {
        if (url == null || url.isBlank()) return null;
        String trimmed = url.trim();
        if (trimmed.regionMatches(true, 0, "www.", 0, 4)) trimmed = "https://" + trimmed;
        try {
            URI uri = URI.create(trimmed);
            return uri.getScheme() == null ? null : uri;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Nullable
    public static Style styleAt(FormattedText text, double x) {
        return styleAt(Language.getInstance().getVisualOrder(text), x);
    }

    @Nullable
    public static Style styleAt(FormattedCharSequence line, double x) {
        if (x < 0) return null;
        Font font = TextUtil.font();
        double[] left = {0};
        Style[] found = {null};
        line.accept((index, style, codepoint) -> {
            left[0] += font.width(FormattedCharSequence.codepoint(codepoint, style));
            if (x < left[0]) {
                found[0] = style;
                return false;
            }
            return true;
        });
        return found[0];
    }

    public static boolean isLink(@Nullable Style style) {
        return style != null && style.getClickEvent() != null;
    }

    public static boolean click(@Nullable Style style) {
        if (!isLink(style)) return false;
        ClickEvent event = style.getClickEvent();
        boolean handled = switch (event.getAction()) {
            case OPEN_URL -> {
                URI uri = parse(event.getValue());
                yield uri != null && ClientUtil.handleClick(uri.getScheme(), uri.getRawSchemeSpecificPart());
            }
            case RUN_COMMAND -> {
                ClientUtil.execClientCommand(event.getValue(), false);
                yield true;
            }
            case COPY_TO_CLIPBOARD -> {
                Minecraft.getInstance().keyboardHandler.setClipboard(event.getValue());
                yield true;
            }
            default -> false;
        };
        if (handled) UiSounds.click();
        return handled;
    }

    @Nullable
    public static Component tooltip(@Nullable Style style) {
        if (style == null) return null;
        HoverEvent hover = style.getHoverEvent();
        if (hover != null) {
            Component text = hover.getValue(HoverEvent.Action.SHOW_TEXT);
            if (text != null) return text;
        }
        ClickEvent click = style.getClickEvent();
        if (click == null) return null;
        return switch (click.getAction()) {
            case OPEN_URL -> Component.literal(click.getValue());
            case COPY_TO_CLIPBOARD -> Component.translatable("chat.copy.click");
            default -> null;
        };
    }
}
