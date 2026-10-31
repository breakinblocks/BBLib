package com.breakinblocks.bblib.ui.core;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public interface Validatable {
    @Nullable
    Component validationError();

    default boolean isValid() {
        return validationError() == null;
    }
}
