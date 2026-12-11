package com.breakinblocks.bblib.ui.util;

import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public final class UiSounds {
    private UiSounds() {
    }

    public static void click() {
        play(SoundEvents.UI_BUTTON_CLICK.value(), 1f);
    }

    public static void play(SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(sound), pitch, 0.25F));
    }
}
