package com.breakinblocks.bblib.platform;

import com.breakinblocks.bblib.platform.services.IClientHelper;
import com.breakinblocks.bblib.fluid.FluidStack;
import com.breakinblocks.bblib.fluid.FabricFluids;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

public final class FabricClientHelper implements IClientHelper {
    public void renderTooltip(net.minecraft.client.gui.GuiGraphics graphics, net.minecraft.client.gui.Font font,
            java.util.List<com.mojang.datafixers.util.Either<net.minecraft.network.chat.FormattedText,
            net.minecraft.world.inventory.tooltip.TooltipComponent>> components, int x, int y) {
        var tooltip = components.stream().flatMap(part -> part.map(
                text -> font.split(text, Math.max(1, Math.min(300, graphics.guiWidth() - 20))).stream()
                        .map(net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent::create),
                data -> java.util.stream.Stream.of(net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent.create(data))))
                .toList();
        ((com.breakinblocks.bblib.mixin.fabric.GuiGraphicsAccessor) graphics).bblib$renderTooltipInternal(
                font, tooltip, x, y, net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner.INSTANCE);
    }
    public KeyMapping createKey(String key, String category) {
        return new KeyMapping(key, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category);
    }
    public String prepareCommand(String command) {
        // ClientPacketListener applies Fabric's command and message callbacks when sending.
        return command;
    }
    public ResourceLocation fluidTexture(FluidStack stack) {
        var sprite = FluidVariantRendering.getSprite(FabricFluids.toVariant(stack));
        return sprite == null ? null : sprite.contents().name();
    }
    public int fluidColor(FluidStack stack) { return FluidVariantRendering.getColor(FabricFluids.toVariant(stack)); }
}
