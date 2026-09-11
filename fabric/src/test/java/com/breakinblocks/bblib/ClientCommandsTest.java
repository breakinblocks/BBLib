package com.breakinblocks.bblib;
import com.breakinblocks.bblib.client.BBLibClient;
import com.mojang.brigadier.CommandDispatcher;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import org.junit.jupiter.api.Test;
import com.breakinblocks.bblib.ui.color.Themes;
import static org.junit.jupiter.api.Assertions.*;
class ClientCommandsTest {
    @Test void themeArgumentAcceptsSuggestedNamespacedId() throws Exception {
        CommandDispatcher<FabricClientCommandSource> dispatcher = new CommandDispatcher<>();
        var method = BBLibClient.class.getDeclaredMethod("registerClientCommands", CommandDispatcher.class);
        method.setAccessible(true);
        method.invoke(null, dispatcher);
        var parsed = dispatcher.parse("bblib theme bblib:dark", null);
        assertFalse(parsed.getReader().canRead());
        assertTrue(parsed.getExceptions().isEmpty());
        assertEquals(Themes.DARK_ID, parsed.getContext().build("bblib theme bblib:dark").getArgument("id", net.minecraft.resources.ResourceLocation.class));
    }

}
