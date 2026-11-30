package dev.swiftly.mixin;

import dev.swiftly.SwiftlyConfig;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Inject(method = "isAmbientOcclusionEnabled", at = @At("HEAD"), cancellable = true)
    private static void swiftly$flatLighting(CallbackInfoReturnable<Boolean> cir) {
        if (SwiftlyConfig.disableAmbientOcclusion) cir.setReturnValue(false);
    }
}