package com.breakinblocks.bblib.platform.services;

import com.breakinblocks.bblib.fluid.FluidStack;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public interface IClientHelper {
    void renderTooltip(net.minecraft.client.gui.GuiGraphicsExtractor graphics, net.minecraft.client.gui.Font font,
            java.util.List<com.mojang.datafixers.util.Either<net.minecraft.network.chat.FormattedText,
            net.minecraft.world.inventory.tooltip.TooltipComponent>> components, int x, int y);
    net.minecraft.client.gui.navigation.ScreenRectangle peekScissor(net.minecraft.client.gui.GuiGraphicsExtractor graphics);
    void submitPictureInPicture(net.minecraft.client.gui.GuiGraphicsExtractor graphics,
            net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState state);
    KeyMapping createKey(String translationKey, KeyMapping.Category category);
    String prepareCommand(String command);
    Identifier fluidTexture(FluidStack stack);
    int fluidColor(FluidStack stack);
}
