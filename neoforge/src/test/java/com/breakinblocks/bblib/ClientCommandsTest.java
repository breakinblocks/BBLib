package com.breakinblocks.bblib;
import com.breakinblocks.bblib.client.BBLibClient;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import org.junit.jupiter.api.Test;
import com.breakinblocks.bblib.ui.color.Themes;
import static org.junit.jupiter.api.Assertions.*;
class ClientCommandsTest {
    @Test void themeArgumentAcceptsSuggestedNamespacedId() throws Exception {
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        var method = BBLibClient.class.getDeclaredMethod("registerClientCommands", RegisterClientCommandsEvent.class);
        method.setAccessible(true);
        method.invoke(null, new RegisterClientCommandsEvent(dispatcher, null));
        var parsed = dispatcher.parse("bblib theme bblib:dark", null);
        assertFalse(parsed.getReader().canRead());
        assertTrue(parsed.getExceptions().isEmpty());
        assertEquals(Themes.DARK_ID, ResourceLocationArgument.getId(parsed.getContext().build("bblib theme bblib:dark"), "id"));
    }

}
