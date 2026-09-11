package com.breakinblocks.bblib.platform;

import com.breakinblocks.bblib.platform.services.IClientHelper;
import com.breakinblocks.bblib.fluid.FluidStack;
import com.breakinblocks.bblib.fluid.NeoForgeFluids;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.ClientHooks;
import com.breakinblocks.bblib.item.FluidTextures;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public final class NeoForgeClientHelper implements IClientHelper {
    public void renderTooltip(net.minecraft.client.gui.GuiGraphicsExtractor graphics, net.minecraft.client.gui.Font font,
            java.util.List<com.mojang.datafixers.util.Either<net.minecraft.network.chat.FormattedText,
            net.minecraft.world.inventory.tooltip.TooltipComponent>> components, int x, int y) {
        graphics.setComponentTooltipFromElementsForNextFrame(font, components, x, y, net.minecraft.world.item.ItemStack.EMPTY);
    }
    public net.minecraft.client.gui.navigation.ScreenRectangle peekScissor(net.minecraft.client.gui.GuiGraphicsExtractor graphics) {
        return graphics.peekScissorStack();
    }
    public void submitPictureInPicture(net.minecraft.client.gui.GuiGraphicsExtractor graphics,
            net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState state) {
        graphics.submitPictureInPictureRenderState(state);
    }
    public KeyMapping createKey(String key, KeyMapping.Category category) {
        return new KeyMapping(key, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category);
    }
    public String prepareCommand(String command) { return ClientHooks.onClientSendMessage(command); }
    public Identifier fluidTexture(FluidStack stack) {
        return FluidTextures.stillTexture(stack);
    }
    public int fluidColor(FluidStack stack) {
        var model = FluidTextures.model(stack);
        return model == null || model.fluidTintSource() == null ? 0xFFFFFFFF
                : model.fluidTintSource().colorAsStack(NeoForgeFluids.toStack(stack));
    }
}
