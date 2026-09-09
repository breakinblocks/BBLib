package com.breakinblocks.bblib.ui.hud;

import com.breakinblocks.bblib.BBLib;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.GuiLayer;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

public final class HudLayer implements GuiLayer {
    public static final Identifier ID = BBLib.id("hud_elements");

    private HudLayer() {
    }

    public static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, ID, new HudLayer());
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        HudRegistry.render(graphics, deltaTracker);
    }
}
