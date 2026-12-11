package com.breakinblocks.bblib.ui.hud;

import com.breakinblocks.bblib.BBLib;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;

public final class HudLayer implements net.neoforged.neoforge.client.gui.HudLayer {
    public static final Identifier ID = BBLib.id("hud_elements");

    private HudLayer() {
    }

    public static void register(RegisterHudLayersEvent event) {
        event.registerAbove(VanillaHudLayers.HOTBAR, ID, new HudLayer());
    }

    @Override
    public void render(GuiGraphicsExtractor graphics) {
        HudRegistry.render(graphics, graphics.deltaTracker());
    }
}
