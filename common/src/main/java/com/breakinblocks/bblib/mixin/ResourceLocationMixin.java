package com.breakinblocks.bblib.mixin;

import com.breakinblocks.bblib.text.StringUtil;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ResourceLocation.class)
public class ResourceLocationMixin {
    @Inject(method = "isValidPath", at = @At("RETURN"), cancellable = true)
    private static void bblib$isValidPath(String path, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && StringUtil.ignoreResourceLocationErrors) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "isValidNamespace", at = @At("RETURN"), cancellable = true)
    private static void bblib$isValidNamespace(String namespace, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && StringUtil.ignoreResourceLocationErrors) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "validPathChar", at = @At("RETURN"), cancellable = true)
    private static void bblib$validPathChar(char c, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && StringUtil.ignoreResourceLocationErrors) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "validNamespaceChar", at = @At("RETURN"), cancellable = true)
    private static void bblib$validNamespaceChar(char c, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && StringUtil.ignoreResourceLocationErrors) {
            cir.setReturnValue(true);
        }
    }
}
