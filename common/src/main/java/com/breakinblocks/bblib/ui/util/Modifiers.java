package com.breakinblocks.bblib.ui.util;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.InputQuirks;

public final class Modifiers {
    private Modifiers() {
    }

    private static boolean down(int left, int right) {
        return InputConstants.isKeyDown(left) || InputConstants.isKeyDown(right);
    }

    public static boolean shift() {
        return down(InputConstants.KEY_LSHIFT, InputConstants.KEY_RSHIFT);
    }

    public static boolean ctrl() {
        if (InputQuirks.REPLACE_CTRL_KEY_WITH_CMD_KEY) {
            return down(InputConstants.KEY_LGUI, InputConstants.KEY_RGUI);
        }
        return down(InputConstants.KEY_LCONTROL, InputConstants.KEY_RCONTROL);
    }

    public static boolean alt() {
        return down(InputConstants.KEY_LALT, InputConstants.KEY_RALT);
    }

    public static boolean shift(int modifiers) {
        return (modifiers & InputConstants.MOD_SHIFT) != 0;
    }

    public static boolean ctrl(int modifiers) {
        return (modifiers & InputQuirks.EDIT_SHORTCUT_KEY_MODIFIER) != 0;
    }

    public static boolean alt(int modifiers) {
        return (modifiers & InputConstants.MOD_ALT) != 0;
    }

    private static boolean editShortcut(int key, int modifiers, int expected) {
        return key == expected && ctrl(modifiers) && !shift(modifiers) && !alt(modifiers);
    }

    public static boolean isSelectAll(int key, int modifiers) {
        return editShortcut(key, modifiers, InputConstants.KEY_A);
    }

    public static boolean isCopy(int key, int modifiers) {
        return editShortcut(key, modifiers, InputConstants.KEY_C);
    }

    public static boolean isPaste(int key, int modifiers) {
        return editShortcut(key, modifiers, InputConstants.KEY_V);
    }

    public static boolean isCut(int key, int modifiers) {
        return editShortcut(key, modifiers, InputConstants.KEY_X);
    }

    public static int step(int base, int shiftStep, int ctrlStep) {
        if (ctrl()) return ctrlStep;
        if (shift()) return shiftStep;
        return base;
    }

    public static int step(int base) {
        return step(base, base * 10, base * 64);
    }

    public static int signedStep(double scrollY, int base, int shiftStep, int ctrlStep) {
        int magnitude = step(base, shiftStep, ctrlStep);
        return scrollY > 0 ? magnitude : -magnitude;
    }
}
