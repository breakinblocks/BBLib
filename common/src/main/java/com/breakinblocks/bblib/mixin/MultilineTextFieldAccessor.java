package com.breakinblocks.bblib.mixin;

import net.minecraft.client.gui.components.MultilineTextField;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MultilineTextField.class)
public interface MultilineTextFieldAccessor {
    @Accessor("selectCursor")
    int bblib$getSelectCursor();

    @Accessor("selectCursor")
    void bblib$setSelectCursor(int cursor);
}
