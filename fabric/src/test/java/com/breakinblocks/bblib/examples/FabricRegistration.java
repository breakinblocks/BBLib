package com.breakinblocks.bblib.examples;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

public final class FabricRegistration {
    public static final MenuType<GrinderMenu> GRINDER = Registry.register(BuiltInRegistries.MENU,
            Identifier.fromNamespaceAndPath("examplemod", "grinder"), new MenuType<>(GrinderMenu::new, FeatureFlags.VANILLA_SET));

    public static void registerScreens() {
        MenuScreens.ScreenConstructor<GrinderMenu, GrinderScreen> screen = GrinderScreen::new;
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(GRINDER), screen);
    }
}
