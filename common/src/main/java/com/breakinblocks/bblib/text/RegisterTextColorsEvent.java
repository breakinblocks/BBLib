package com.breakinblocks.bblib.text;

import net.minecraft.network.chat.TextColor;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import java.util.Map;

public class RegisterTextColorsEvent {
    private static final List<Consumer<RegisterTextColorsEvent>> LISTENERS = new CopyOnWriteArrayList<>();

    private static RegisterTextColorsEvent active;

    /** Late listeners also run immediately, so mod initialization order cannot hide colors. */
    public static synchronized void registerListener(Consumer<RegisterTextColorsEvent> listener) {
        java.util.Objects.requireNonNull(listener);
        if (active == null) LISTENERS.add(listener);
        else listener.accept(active);
    }

    public void post() {
        synchronized (RegisterTextColorsEvent.class) {
            active = this;
            LISTENERS.forEach(listener -> listener.accept(this));
            LISTENERS.clear();
        }
    }

    private final Map<String, TextColor> colors;

    public RegisterTextColorsEvent(Map<String, TextColor> colors) {
        this.colors = colors;
    }

    public void register(String id, TextColor color) {
        colors.put(id, color);
        TextColors.addCustomColor(id, color);
    }
}
