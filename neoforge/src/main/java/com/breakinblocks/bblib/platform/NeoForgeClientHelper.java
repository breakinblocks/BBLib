package com.breakinblocks.bblib.platform;

import com.breakinblocks.bblib.platform.services.IClientHelper;
import com.breakinblocks.bblib.fluid.FluidStack;
import com.breakinblocks.bblib.fluid.NeoForgeFluids;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public final class NeoForgeClientHelper implements IClientHelper {
    public void renderTooltip(net.minecraft.client.gui.GuiGraphics graphics, net.minecraft.client.gui.Font font,
            java.util.List<com.mojang.datafixers.util.Either<net.minecraft.network.chat.FormattedText,
            net.minecraft.world.inventory.tooltip.TooltipComponent>> components, int x, int y) {
        graphics.renderComponentTooltipFromElements(font, components, x, y, net.minecraft.world.item.ItemStack.EMPTY);
    }
    public KeyMapping createKey(String key, String category) {
        return new KeyMapping(key, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category);
    }
    public String prepareCommand(String command) { return ClientHooks.onClientSendMessage(command); }
    public ResourceLocation fluidTexture(FluidStack stack) {
        return IClientFluidTypeExtensions.of(stack.getFluid()).getStillTexture(NeoForgeFluids.toStack(stack));
    }
    public int fluidColor(FluidStack stack) {
        return IClientFluidTypeExtensions.of(stack.getFluid()).getTintColor(NeoForgeFluids.toStack(stack));
    }
}
