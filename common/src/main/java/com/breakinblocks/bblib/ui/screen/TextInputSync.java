package com.breakinblocks.bblib.ui.screen;

import com.breakinblocks.bblib.ui.core.UiRoot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

final class TextInputSync {
    private TextInputSync() {
    }

    static void update(Screen screen, UiRoot root) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() != screen) return;
        mc.textInputManager().onTextInputFocusChange(root, root.wantsTextInput());
    }
}
