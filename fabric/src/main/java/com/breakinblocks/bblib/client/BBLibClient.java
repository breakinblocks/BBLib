package com.breakinblocks.bblib.client;

import com.breakinblocks.bblib.BBLib;
import com.breakinblocks.bblib.client.demo.DemoScreen;
import com.breakinblocks.bblib.ui.screen.ThemePlaygroundScreen;
import com.breakinblocks.bblib.platform.Services;
import com.breakinblocks.bblib.ui.color.ThemeLoader;
import com.breakinblocks.bblib.ui.color.Themes;
import com.breakinblocks.bblib.ui.debug.UiInspector;
import com.breakinblocks.bblib.ui.doc.UiLayouts;
import com.breakinblocks.bblib.ui.doc.editor.UiEditorScreen;
import com.breakinblocks.bblib.ui.hud.HudEditScreen;

import com.breakinblocks.bblib.ui.hud.HudKeyBindings;
import com.breakinblocks.bblib.ui.hud.HudRegistry;
import com.breakinblocks.bblib.ui.screen.BBLibCursor;
import com.breakinblocks.bblib.ui.screen.LayoutScreen;
import com.breakinblocks.bblib.ui.util.ClientTasks;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.server.packs.PackType;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

public final class BBLibClient implements ClientModInitializer {
    /** Legacy identifiers retained for saved bindings; registration is now opt-in through HudKeyBindings. */
    public static final String CATEGORY = HudKeyBindings.CATEGORY;
    public static final KeyMapping EDIT_HUD = HudKeyBindings.EDIT_HUD;

    public BBLibClient() {}

    @Override public void onInitializeClient() {
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new FabricThemeLoader());
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new FabricUiLayoutLoader());
        HudRenderCallback.EVENT.register(HudRegistry::render);
        ClientTickEvents.END_CLIENT_TICK.register(BBLibClient::onClientTick);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> registerClientCommands(dispatcher));
    }

    private static void onClientTick(Minecraft client) {
        Minecraft mc = Minecraft.getInstance();
        ClientTasks.drain();
        BBLibCursor.tick();
        HudKeyBindings.tick(mc);
        while (EDIT_HUD.consumeClick()) {
            if (mc.screen == null && mc.player != null) {
                HudEditScreen.open();
            }
        }
        if (mc.player != null && (mc.screen == null || mc.screen instanceof HudEditScreen)) {
            HudRegistry.tick();
        }
    }

    private static void registerClientCommands(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommandManager.literal(BBLib.MOD_ID)
                .then(ClientCommandManager.literal("hud").executes(ctx -> {
                    Minecraft.getInstance().tell(HudEditScreen::open);
                    return 1;
                }))
                .then(ClientCommandManager.literal("playground").executes(ctx -> {
                    Minecraft.getInstance().tell(() -> Minecraft.getInstance().setScreen(new ThemePlaygroundScreen(null)));
                    return 1;
                }))
                .then(ClientCommandManager.literal("demo").requires(source -> Services.PLATFORM.isDevelopmentEnvironment()).executes(ctx -> {
                    Minecraft.getInstance().tell(() -> Minecraft.getInstance().setScreen(new DemoScreen(null)));
                    return 1;
                }))
                .then(ClientCommandManager.literal("inspect").requires(source -> Services.PLATFORM.isDevelopmentEnvironment()).executes(ctx -> {
                    boolean on = UiInspector.toggle();
                    ctx.getSource().sendFeedback(Component.translatable(on ? "commands.bblib.inspect.on" : "commands.bblib.inspect.off"));
                    return 1;
                }))
                .then(ClientCommandManager.literal("ui").requires(source -> Services.PLATFORM.isDevelopmentEnvironment())
                        .then(ClientCommandManager.literal("list").executes(ctx -> {
                            String ids = String.join(", ", UiLayouts.ids().stream().map(ResourceLocation::toString).toList());
                            ctx.getSource().sendFeedback(Component.translatable("commands.bblib.ui.list", ids.isEmpty() ? "-" : ids));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("open").then(ClientCommandManager.argument("id", ResourceLocationArgument.id())
                                .suggests((ctx, builder) -> {
                                    for (ResourceLocation id : UiLayouts.ids()) builder.suggest(id.toString());
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> {
                                    ResourceLocation id = ctx.getArgument("id", ResourceLocation.class);
                                    Minecraft.getInstance().tell(() -> Minecraft.getInstance().setScreen(new LayoutScreen(id, Component.literal(id.toString()), null)));
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("edit")
                                .executes(ctx -> {
                                    Minecraft.getInstance().tell(() -> UiEditorScreen.open(null));
                                    return 1;
                                })
                                .then(ClientCommandManager.argument("id", ResourceLocationArgument.id())
                                        .suggests((ctx, builder) -> {
                                            for (ResourceLocation id : UiLayouts.ids()) builder.suggest(id.toString());
                                            return builder.buildFuture();
                                        })
                                        .executes(ctx -> {
                                            ResourceLocation id = ctx.getArgument("id", ResourceLocation.class);
                                            Minecraft.getInstance().tell(() -> UiEditorScreen.open(id));
                                            return 1;
                                        }))))
                .then(ClientCommandManager.literal("themes").executes(ctx -> {
                    StringBuilder builder = new StringBuilder();
                    for (ResourceLocation id : Themes.ids()) {
                        if (builder.length() > 0) builder.append(", ");
                        builder.append(id);
                    }
                    ctx.getSource().sendFeedback(Component.translatable("commands.bblib.themes", Themes.getDefaultId().toString(), builder.toString()));
                    return 1;
                }))
                .then(ClientCommandManager.literal("theme")
                        .then(ClientCommandManager.argument("id", ResourceLocationArgument.id())
                                .suggests((ctx, builder) -> {
                                    for (ResourceLocation id : Themes.ids()) {
                                        builder.suggest(id.toString());
                                    }
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> {
                                    ResourceLocation id = ctx.getArgument("id", ResourceLocation.class);
                                    if (id == null || Themes.find(id) == null) {
                                        ctx.getSource().sendError(Component.translatable("commands.bblib.theme.unknown", String.valueOf(id)));
                                        return 0;
                                    }
                                    Themes.setDefault(id);
                                    ctx.getSource().sendFeedback(Component.translatable("commands.bblib.theme.set", id.toString()));
                                    return 1;
                                })))
                .then(ClientCommandManager.literal("reload").executes(ctx -> {
                    ThemeLoader.loadConfig();
                    HudRegistry.load();
                    ctx.getSource().sendFeedback(Component.translatable("commands.bblib.reloaded"));
                    return 1;
                }))
                .then(ClientCommandManager.argument("serverCommand", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand().create();
                        })));
    }
}
