package com.breakinblocks.bblib.client;

import net.minecraft.resources.ResourceLocation;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class CustomClickEvent {
    private static final List<Consumer<CustomClickEvent>> LISTENERS = new CopyOnWriteArrayList<>();

    public static void registerListener(Consumer<CustomClickEvent> listener) { LISTENERS.add(listener); }

    public void post() { LISTENERS.forEach(listener -> listener.accept(this)); }

    private final ResourceLocation id;
    private boolean handled;

    public CustomClickEvent(ResourceLocation id) {
        this.id = id;
    }

    public ResourceLocation getId() {
        return id;
    }

    public void setHandled() {
        this.handled = true;
    }

    public boolean isHandled() {
        return handled;
    }
}
