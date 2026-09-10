package com.breakinblocks.bblib.client;

import com.breakinblocks.bblib.BBLib;
import com.breakinblocks.bblib.client.demo.DemoScreen;
import com.breakinblocks.bblib.ui.color.ThemeLoader;
import com.breakinblocks.bblib.ui.color.Themes;
import com.breakinblocks.bblib.ui.hud.HudEditScreen;
import com.breakinblocks.bblib.ui.hud.HudLayer;
import com.breakinblocks.bblib.ui.hud.HudRegistry;
import com.breakinblocks.bblib.ui.render.ViewportRenderState;
import com.breakinblocks.bblib.ui.render.ViewportRenderer;
import com.breakinblocks.bblib.ui.screen.BBLibCursor;
import com.breakinblocks.bblib.ui.util.ClientTasks;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

public final class BBLibClient {
    public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(BBLib.id("main"));
    public static final KeyMapping EDIT_HUD = new KeyMapping("key.bblib.edit_hud", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, CATEGORY);

    private BBLibClient() {
    }

    public static void init(IEventBus modBus, ModContainer container) {
        modBus.addListener(BBLibClient::registerReloadListeners);
        modBus.addListener(BBLibClient::registerGuiLayers);
        modBus.addListener(BBLibClient::registerKeyMappings);
        modBus.addListener(BBLibClient::registerPictureInPictureRenderers);
        NeoForge.EVENT_BUS.addListener(BBLibClient::registerClientCommands);
        NeoForge.EVENT_BUS.addListener(BBLibClient::onClientTick);
    }

    private static void registerReloadListeners(AddClientReloadListenersEvent event) {
        event.addListener(BBLib.id("themes"), new ThemeLoader());
    }

    private static void registerPictureInPictureRenderers(RegisterPictureInPictureRenderersEvent event) {
        event.register(ViewportRenderState.class, ViewportRenderer::new);
    }

    private static void registerGuiLayers(RegisterGuiLayersEvent event) {
        HudLayer.register(event);
    }

    private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(EDIT_HUD);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientTasks.drain();
        BBLibCursor.tick();
        while (EDIT_HUD.consumeClick()) {
            if (mc.screen == null && mc.player != null) {
                HudEditScreen.open();
            }
        }
        if (mc.screen == null && mc.player != null) {
            HudRegistry.tick();
        }
    }

    private static void registerClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(LiteralArgumentBuilder.<CommandSourceStack>literal(BBLib.MOD_ID)
                .then(LiteralArgumentBuilder.<CommandSourceStack>literal("hud").executes(ctx -> {
                    Minecraft.getInstance().execute(HudEditScreen::open);
                    return 1;
                }))
                .then(LiteralArgumentBuilder.<CommandSourceStack>literal("demo").executes(ctx -> {
                    Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(new DemoScreen(null)));
                    return 1;
                }))
                .then(LiteralArgumentBuilder.<CommandSourceStack>literal("themes").executes(ctx -> {
                    StringBuilder builder = new StringBuilder();
                    for (Identifier id : Themes.ids()) {
                        if (builder.length() > 0) builder.append(", ");
                        builder.append(id);
                    }
                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.bblib.themes", Themes.getDefaultId().toString(), builder.toString()), false);
                    return 1;
                }))
                .then(LiteralArgumentBuilder.<CommandSourceStack>literal("theme")
                        .then(RequiredArgumentBuilder.<CommandSourceStack, Identifier>argument("id", IdentifierArgument.id())
                                .suggests((ctx, builder) -> {
                                    for (Identifier id : Themes.ids()) {
                                        builder.suggest(id.toString());
                                    }
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> {
                                    Identifier id = IdentifierArgument.getId(ctx, "id");
                                    if (id == null || Themes.find(id) == null) {
                                        ctx.getSource().sendFailure(Component.translatable("commands.bblib.theme.unknown", String.valueOf(id)));
                                        return 0;
                                    }
                                    Themes.setDefault(id);
                                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.bblib.theme.set", id.toString()), false);
                                    return 1;
                                })))
                .then(LiteralArgumentBuilder.<CommandSourceStack>literal("reload").executes(ctx -> {
                    ThemeLoader.loadConfig();
                    HudRegistry.load();
                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.bblib.reloaded"), false);
                    return 1;
                })));
    }
}
