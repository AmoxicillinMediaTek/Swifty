package dev.swiftly.mixin;

import dev.swiftly.SwiftlyConfig;
import net.minecraft.client.render.TexturedRenderLayers;
import net.minecraft.client.render.block.entity.state.ChestBlockEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(TexturedRenderLayers.class)
public abstract class ChestTexturesMixin {
    @ModifyVariable(method = "getChestTextureId(Lnet/minecraft/client/render/block/entity/state/ChestBlockEntityRenderState$Variant;Lnet/minecraft/block/enums/ChestType;)Lnet/minecraft/client/util/SpriteIdentifier;", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static ChestBlockEntityRenderState.Variant swiftly$normalChest(ChestBlockEntityRenderState.Variant variant) {
        return SwiftlyConfig.skipSeasonalChests && variant == ChestBlockEntityRenderState.Variant.CHRISTMAS ? ChestBlockEntityRenderState.Variant.REGULAR : variant;
    }
}