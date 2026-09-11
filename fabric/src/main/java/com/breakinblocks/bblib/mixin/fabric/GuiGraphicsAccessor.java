package com.breakinblocks.bblib.mixin.fabric;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import java.util.List;
@Mixin(GuiGraphicsExtractor.class)
public interface GuiGraphicsAccessor {
    @Invoker("setTooltipForNextFrameInternal")
    void bblib$setTooltipForNextFrame(Font font, List<ClientTooltipComponent> components, int x, int y, ClientTooltipPositioner positioner, net.minecraft.resources.Identifier style, boolean replaceExisting);
}
