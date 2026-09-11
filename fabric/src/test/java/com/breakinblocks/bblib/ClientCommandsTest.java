package com.breakinblocks.bblib;
import com.breakinblocks.bblib.client.BBLibClient;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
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
        assertEquals(Themes.DARK_ID, parsed.getContext().build("bblib theme bblib:dark").getArgument("id", net.minecraft.resources.Identifier.class));
    }
    @Test void serverSubcommandsFallThroughToServerDispatcher() throws Exception {
        CommandDispatcher<FabricClientCommandSource> dispatcher = new CommandDispatcher<>();
        var method = BBLibClient.class.getDeclaredMethod("registerClientCommands", CommandDispatcher.class);
        method.setAccessible(true);
        method.invoke(null, dispatcher);
        for (String command : new String[]{"bblib nbtedit", "bblib nbtedit item", "bblib nbtedit block 1 2 3"}) {
            var exception = assertThrows(CommandSyntaxException.class, () -> dispatcher.execute(command, null));
            assertSame(CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand(), exception.getType());
        }
        // Literal client subcommands still take precedence over the fallback.
        var parsed = dispatcher.parse("bblib theme bblib:dark", null);
        assertEquals("theme", parsed.getContext().getNodes().get(1).getNode().getName());
    }
}
