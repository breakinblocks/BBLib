package com.breakinblocks.bblib;

import com.breakinblocks.bblib.command.BBCommands;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ParseBox;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.PermissionProviderCheck;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ServerCommandsTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static CommandDispatcher<CommandSourceStack> dispatcher() {
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        BBCommands.register(dispatcher);
        return dispatcher;
    }

    @Test
    void commandTreeConvertsTheWayServerStartupDoes() {
        assertDoesNotThrow(() -> SuggestionBox.fromFullTree(dispatcher()));
        assertDoesNotThrow(() -> ParseBox.fromFullTree(dispatcher()));
    }

    @Test
    void nbtEditNeedsGamemaster() {
        var requirement = dispatcher().getRoot().getChild("bblib").getChild("nbtedit").getRequirement();
        var check = assertInstanceOf(PermissionProviderCheck.class, requirement);
        assertTrue(check.test().check(LevelBasedPermissionSet.GAMEMASTER));
        assertFalse(check.test().check(LevelBasedPermissionSet.MODERATOR));
    }
}
