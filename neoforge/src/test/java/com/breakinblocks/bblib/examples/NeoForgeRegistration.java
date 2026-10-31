package com.breakinblocks.bblib.examples;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class NeoForgeRegistration {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, "examplemod");
    public static final Supplier<MenuType<GrinderMenu>> GRINDER =
            MENUS.register("grinder", () -> new MenuType<>(GrinderMenu::new, FeatureFlags.VANILLA_SET));

    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(GRINDER.get(), GrinderScreen::new);
    }
}
