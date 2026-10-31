package com.breakinblocks.bblib.examples;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

import java.util.function.Supplier;

public final class ExampleMenus {
    public static final Supplier<MenuType<GrinderMenu>> GRINDER = () -> null;

    private ExampleMenus() {
    }

    public static MenuType<GrinderMenu> createType() {
        return new MenuType<>(GrinderMenu::new, FeatureFlags.VANILLA_SET);
    }

    public static void open(ServerPlayer player, Grinder grinder, Component title) {
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new GrinderMenu(id, inventory, grinder), title));
    }
}
