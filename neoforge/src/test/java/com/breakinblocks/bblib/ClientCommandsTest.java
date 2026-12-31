package com.breakinblocks.bblib;
import com.breakinblocks.bblib.client.BBLibClient;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.commands.CommandBox;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.suggestions.AskServer;
import net.minecraft.commands.suggestions.CustomSuggestion;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.minecraft.commands.arguments.IdentifierArgument;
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
        assertEquals(Themes.DARK_ID, IdentifierArgument.getId(parsed.getContext().build("bblib theme bblib:dark"), "id"));
    }

    @Test void clientCommandsMergeIntoSuggestionsOnLogin() throws Exception {
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        var method = BBLibClient.class.getDeclaredMethod("registerClientCommands", RegisterClientCommandsEvent.class);
        method.setAccessible(true);
        method.invoke(null, new RegisterClientCommandsEvent(dispatcher, null));
        assertMergeable(dispatcher.getRoot());
        var id = assertInstanceOf(ArgumentCommandNode.class, dispatcher.getRoot().getChild("bblib").getChild("theme").getChild("id"));
        var suggested = CustomSuggestion.unwrapOrThrow(id.getCustomSuggestions()).generate(null, new SuggestionsBuilder("", 0)).get();
        assertTrue(suggested.getList().stream().anyMatch(s -> s.getText().equals(Themes.DARK_ID.toString())));
    }

    private static void assertMergeable(CommandNode<CommandSourceStack> node) {
        for (CommandNode<CommandSourceStack> child : node.getChildren()) {
            assertDoesNotThrow(() -> CommandBox.convertNodePermissionCheck(child.getRequirement()), child.getName());
            if (child instanceof ArgumentCommandNode<CommandSourceStack, ?> argument && argument.getCustomSuggestions() != null) {
                var custom = assertDoesNotThrow(() -> CustomSuggestion.unwrapOrThrow(argument.getCustomSuggestions()), child.getName());
                assertNotSame(AskServer.TYPE, custom.serializable().type());
            }
            assertMergeable(child);
        }
    }
}
