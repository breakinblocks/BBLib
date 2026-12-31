package com.breakinblocks.bblib;

import com.breakinblocks.bblib.integration.jei.BBJeiPlugin;
import mezz.jei.library.load.registration.GuiHandlerRegistration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class JeiPluginTest {
    @Test
    void jeiAcceptsGuiHandlers() throws Exception {
        var constructor = GuiHandlerRegistration.class.getConstructors()[0];
        var registration = (GuiHandlerRegistration) constructor.newInstance(new Object[constructor.getParameterCount()]);
        assertDoesNotThrow(() -> new BBJeiPlugin().registerGuiHandlers(registration));
    }
}
