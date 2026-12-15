package com.breakinblocks.bblib.client;

import com.breakinblocks.bblib.BBLib;
import com.breakinblocks.bblib.client.demo.DemoScreen;
import com.breakinblocks.bblib.ui.screen.ThemePlaygroundScreen;
import com.breakinblocks.bblib.platform.Services;
import com.breakinblocks.bblib.ui.color.ThemeLoader;
import com.breakinblocks.bblib.ui.color.Themes;
import com.breakinblocks.bblib.ui.debug.UiInspector;
import com.breakinblocks.bblib.ui.doc.UiLayoutLoader;
import com.breakinblocks.bblib.ui.doc.UiLayouts;
import com.breakinblocks.bblib.ui.doc.editor.UiEditorScreen;
import com.breakinblocks.bblib.ui.hud.HudEditScreen;
import com.breakinblocks.bblib.ui.hud.HudLayer;
import com.breakinblocks.bblib.ui.hud.HudKeyBindings;
import com.breakinblocks.bblib.ui.hud.HudRegistry;
import com.breakinblocks.bblib.ui.screen.BBLibCursor;
import com.breakinblocks.bblib.ui.screen.LayoutScreen;
import com.breakinblocks.bblib.ui.util.ClientTasks;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class BBLibClient {
    /** Legacy identifiers retained for saved bindings; registration is now opt-in through HudKeyBindings. */
    public static final String CATEGORY = HudKeyBindings.CATEGORY;
    public static final KeyMapping EDIT_HUD = HudKeyBindings.EDIT_HUD;

    private BBLibClient() {
    }

    public static void init(IEventBus modBus, ModContainer container) {
        if (Minecraft.getInstance() == null) {
            return;
        }
        modBus.addListener(BBLibClient::registerReloadListeners);
        modBus.addListener(BBLibClient::registerGuiLayers);
        NeoForge.EVENT_BUS.addListener(BBLibClient::registerClientCommands);
        NeoForge.EVENT_BUS.addListener(BBLibClient::onClientTick);
    }

    private static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new ThemeLoader());
        event.registerReloadListener(new UiLayoutLoader());
    }

    private static void registerGuiLayers(RegisterGuiLayersEvent event) {
        HudLayer.register(event);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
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

    private static void registerClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(BBLib.MOD_ID)
                .then(Commands.literal("hud").executes(ctx -> {
                    Minecraft.getInstance().tell(HudEditScreen::open);
                    return 1;
                }))
                .then(Commands.literal("playground").executes(ctx -> {
                    Minecraft.getInstance().tell(() -> Minecraft.getInstance().setScreen(new ThemePlaygroundScreen(null)));
                    return 1;
                }))
                .then(Commands.literal("demo").requires(source -> Services.PLATFORM.isDevelopmentEnvironment()).executes(ctx -> {
                    Minecraft.getInstance().tell(() -> Minecraft.getInstance().setScreen(new DemoScreen(null)));
                    return 1;
                }))
                .then(Commands.literal("inspect").requires(source -> Services.PLATFORM.isDevelopmentEnvironment()).executes(ctx -> {
                    boolean on = UiInspector.toggle();
                    ctx.getSource().sendSuccess(() -> Component.translatable(on ? "commands.bblib.inspect.on" : "commands.bblib.inspect.off"), false);
                    return 1;
                }))
                .then(Commands.literal("ui").requires(source -> Services.PLATFORM.isDevelopmentEnvironment())
                        .then(Commands.literal("list").executes(ctx -> {
                            String ids = String.join(", ", UiLayouts.ids().stream().map(ResourceLocation::toString).toList());
                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.bblib.ui.list", ids.isEmpty() ? "-" : ids), false);
                            return 1;
                        }))
                        .then(Commands.literal("open").then(Commands.argument("id", ResourceLocationArgument.id())
                                .suggests((ctx, builder) -> {
                                    for (ResourceLocation id : UiLayouts.ids()) builder.suggest(id.toString());
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> {
                                    ResourceLocation id = ResourceLocationArgument.getId(ctx, "id");
                                    Minecraft.getInstance().tell(() -> Minecraft.getInstance().setScreen(new LayoutScreen(id, Component.literal(id.toString()), null)));
                                    return 1;
                                })))
                        .then(Commands.literal("edit")
                                .executes(ctx -> {
                                    Minecraft.getInstance().tell(() -> UiEditorScreen.open(null));
                                    return 1;
                                })
                                .then(Commands.argument("id", ResourceLocationArgument.id())
                                        .suggests((ctx, builder) -> {
                                            for (ResourceLocation id : UiLayouts.ids()) builder.suggest(id.toString());
                                            return builder.buildFuture();
                                        })
                                        .executes(ctx -> {
                                            ResourceLocation id = ResourceLocationArgument.getId(ctx, "id");
                                            Minecraft.getInstance().tell(() -> UiEditorScreen.open(id));
                                            return 1;
                                        }))))
                .then(Commands.literal("themes").executes(ctx -> {
                    StringBuilder builder = new StringBuilder();
                    for (ResourceLocation id : Themes.ids()) {
                        if (builder.length() > 0) builder.append(", ");
                        builder.append(id);
                    }
                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.bblib.themes", Themes.getDefaultId().toString(), builder.toString()), false);
                    return 1;
                }))
                .then(Commands.literal("theme")
                        .then(Commands.argument("id", ResourceLocationArgument.id())
                                .suggests((ctx, builder) -> {
                                    for (ResourceLocation id : Themes.ids()) {
                                        builder.suggest(id.toString());
                                    }
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> {
                                    ResourceLocation id = ResourceLocationArgument.getId(ctx, "id");
                                    if (id == null || Themes.find(id) == null) {
                                        ctx.getSource().sendFailure(Component.translatable("commands.bblib.theme.unknown", String.valueOf(id)));
                                        return 0;
                                    }
                                    Themes.setDefault(id);
                                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.bblib.theme.set", id.toString()), false);
                                    return 1;
                                })))
                .then(Commands.literal("reload").executes(ctx -> {
                    ThemeLoader.loadConfig();
                    HudRegistry.load();
                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.bblib.reloaded"), false);
                    return 1;
                })));
    }
}
