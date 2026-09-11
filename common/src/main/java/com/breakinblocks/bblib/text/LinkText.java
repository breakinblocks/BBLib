package com.breakinblocks.bblib.text;

import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import java.util.regex.Pattern;

/** URL detection used by platforms without a chat-link helper. */
public final class LinkText {
    private static final Pattern URL = Pattern.compile("(?i)\\b(?:https?://|www\\.)[^\\s<>]+");
    private LinkText() {}

    public static Component withLinks(String text) {
        var result = Component.empty();
        var matcher = URL.matcher(text);
        int end = 0;
        while (matcher.find()) {
            int linkEnd = matcher.end();
            while (linkEnd > matcher.start() && ".,;:!?)]}".indexOf(text.charAt(linkEnd - 1)) >= 0) linkEnd--;
            String label = text.substring(matcher.start(), linkEnd);
            String url = label.regionMatches(true, 0, "www.", 0, 4) ? "https://" + label : label;
            result.append(text.substring(end, matcher.start()));
            var link = Component.literal(label);
            try {
                var click = new ClickEvent.OpenUrl(java.net.URI.create(url));
                link.withStyle(style -> style.withClickEvent(click));
            } catch (IllegalArgumentException ignored) {
                // Preserve malformed URLs as ordinary text.
            }
            result.append(link);
            end = linkEnd;
        }
        return result.append(text.substring(end));
    }
}
