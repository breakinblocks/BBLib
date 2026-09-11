package com.breakinblocks.bblib.platform.services;

import com.breakinblocks.bblib.fluid.FluidStack;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;

public interface IClientHelper {
    void renderTooltip(net.minecraft.client.gui.GuiGraphics graphics, net.minecraft.client.gui.Font font,
            java.util.List<com.mojang.datafixers.util.Either<net.minecraft.network.chat.FormattedText,
            net.minecraft.world.inventory.tooltip.TooltipComponent>> components, int x, int y);
    KeyMapping createKey(String translationKey, String category);
    String prepareCommand(String command);
    ResourceLocation fluidTexture(FluidStack stack);
    int fluidColor(FluidStack stack);
}
