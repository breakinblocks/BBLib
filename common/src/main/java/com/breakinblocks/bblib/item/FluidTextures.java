package com.breakinblocks.bblib.item;

import net.minecraft.client.Minecraft;
import com.breakinblocks.bblib.platform.ClientServices;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import com.breakinblocks.bblib.fluid.FluidStack;
import org.jetbrains.annotations.Nullable;

public final class FluidTextures {
    private FluidTextures() {
    }

    @Nullable
    public static FluidModel model(FluidStack stack) {
        if (stack.isEmpty()) return null;
        return Minecraft.getInstance().getModelManager().getFluidStateModelSet()
                .get(stack.getFluid().defaultFluidState());
    }

    @Nullable
    public static Identifier stillTexture(FluidStack stack) {
        FluidModel model = model(stack);
        return model == null ? null : model.stillMaterial().sprite().contents().name();
    }

    public static int color(FluidStack stack) {
        FluidModel model = model(stack);
        if (model == null) return 0xFFFFFFFF;
        int tint = ClientServices.PLATFORM.fluidColor(stack);
        return (tint >>> 24) == 0 ? tint | 0xFF000000 : tint;
    }

    @Nullable
    public static TextureAtlasSprite stillSprite(FluidStack stack) {
        FluidModel model = model(stack);
        return model == null ? null : model.stillMaterial().sprite();
    }
}
