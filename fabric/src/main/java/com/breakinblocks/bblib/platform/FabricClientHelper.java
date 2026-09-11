package com.breakinblocks.bblib.platform;

import com.breakinblocks.bblib.platform.services.IClientHelper;
import com.breakinblocks.bblib.fluid.FluidStack;
import com.breakinblocks.bblib.fluid.FabricFluids;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.minecraft.client.KeyMapping;
import com.breakinblocks.bblib.item.FluidTextures;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class FabricClientHelper implements IClientHelper {
    public void renderTooltip(net.minecraft.client.gui.GuiGraphicsExtractor graphics, net.minecraft.client.gui.Font font,
            java.util.List<com.mojang.datafixers.util.Either<net.minecraft.network.chat.FormattedText,
            net.minecraft.world.inventory.tooltip.TooltipComponent>> components, int x, int y) {
        var tooltip = components.stream().flatMap(part -> part.map(
                text -> font.split(text, Math.max(1, Math.min(300, graphics.guiWidth() - 20))).stream()
                        .map(net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent::create),
                data -> java.util.stream.Stream.of(net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent.create(data))))
                .toList();
        ((com.breakinblocks.bblib.mixin.fabric.GuiGraphicsAccessor) graphics).bblib$setTooltipForNextFrame(
                font, tooltip, x, y, net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner.INSTANCE, null, false);
    }
    public net.minecraft.client.gui.navigation.ScreenRectangle peekScissor(net.minecraft.client.gui.GuiGraphicsExtractor graphics) {
        return graphics.scissorStack.peek();
    }
    public void submitPictureInPicture(net.minecraft.client.gui.GuiGraphicsExtractor graphics,
            net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState state) {
        graphics.guiRenderState.addPicturesInPictureState(state);
    }
    public KeyMapping createKey(String key, KeyMapping.Category category) {
        return new KeyMapping(key, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category);
    }
    public String prepareCommand(String command) {
        // ClientPacketListener applies Fabric's command and message callbacks when sending.
        return command;
    }
    public Identifier fluidTexture(FluidStack stack) {
        return FluidTextures.stillTexture(stack);
    }
    public int fluidColor(FluidStack stack) { return FluidVariantRendering.getColor(FabricFluids.toVariant(stack)); }
}
