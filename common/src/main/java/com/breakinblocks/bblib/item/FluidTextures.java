package com.breakinblocks.bblib.item;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import com.breakinblocks.bblib.platform.ClientServices;
import com.breakinblocks.bblib.fluid.FluidStack;
import org.jetbrains.annotations.Nullable;

public final class FluidTextures {
    private FluidTextures() {
    }

    @Nullable
    public static ResourceLocation stillTexture(FluidStack stack) {
        if (stack.isEmpty()) return null;
        return ClientServices.PLATFORM.fluidTexture(stack);
    }

    public static int color(FluidStack stack) {
        if (stack.isEmpty()) return 0xFFFFFFFF;
        int tint = ClientServices.PLATFORM.fluidColor(stack);
        return (tint >>> 24) == 0 ? tint | 0xFF000000 : tint;
    }

    @Nullable
    public static TextureAtlasSprite stillSprite(FluidStack stack) {
        ResourceLocation texture = stillTexture(stack);
        if (texture == null) return null;
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
    }
}
