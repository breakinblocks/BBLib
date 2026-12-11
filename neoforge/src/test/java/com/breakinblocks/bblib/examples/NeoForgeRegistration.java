package com.breakinblocks.bblib.examples;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class NeoForgeRegistration {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, "examplemod");
    public static final DeferredHolder<MenuType<?>, MenuType<GrinderMenu>> GRINDER =
            MENUS.register("grinder", () -> new MenuType<>(GrinderMenu::new, FeatureFlags.VANILLA_SET));

    public static final class Client {
        public static final DependentDeferredRegister.MenuScreen SCREENS = DependentDeferredRegister.createMenuScreens("examplemod");
        public static final DeferredHolder<MenuScreens.ScreenConstructor<?, ?>, MenuScreens.ScreenConstructor<GrinderMenu, GrinderScreen>> GRINDER_SCREEN =
                SCREENS.registerScreen(GRINDER, GrinderScreen::new);
    }
}
