package com.breakinblocks.bblib.nbtedit;

import com.breakinblocks.bblib.ui.widget.TextField;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** Lossless single-line representation of NBT strings, using backslash escapes. */
final class NbtStringEditor {
    private NbtStringEditor() {
    }

    static TextField field() {
        return new TextField().maxLength(Integer.MAX_VALUE).validator(NbtStringEditor::isValid)
                .tooltip(Component.literal("Escapes: \\n newline, \\t tab, \\\\ backslash, \\uXXXX character. Maximum: 65535 NBT string bytes."));
    }

    static String encode(String value) {
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 32 || c == 127 || c == '\u00a7' || Character.isSurrogate(c)) {
                        out.append("\\u");
                        String hex = Integer.toHexString(c);
                        out.append("0".repeat(4 - hex.length())).append(hex);
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        return out.toString();
    }

    @Nullable
    static String decode(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c != '\\') {
                out.append(c);
                continue;
            }
            if (++i == text.length()) return null;
            switch (text.charAt(i)) {
                case '\\' -> out.append('\\');
                case 'n' -> out.append('\n');
                case 'r' -> out.append('\r');
                case 't' -> out.append('\t');
                case 'u' -> {
                    if (i + 4 >= text.length()) return null;
                    int value = 0;
                    for (int j = 0; j < 4; j++) {
                        int digit = Character.digit(text.charAt(++i), 16);
                        if (digit < 0) return null;
                        value = value * 16 + digit;
                    }
                    out.append((char) value);
                }
                default -> { return null; }
            }
        }
        return out.toString();
    }

    static boolean isValid(String text) {
        String value = decode(text);
        if (value == null) return false;
        // NBT writes strings with DataOutput.writeUTF's 65535-byte modified UTF-8 limit.
        int bytes = 0;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            bytes += c >= 1 && c <= 127 ? 1 : c <= 2047 ? 2 : 3;
            if (bytes > 65535) return false;
        }
        return true;
    }
}
