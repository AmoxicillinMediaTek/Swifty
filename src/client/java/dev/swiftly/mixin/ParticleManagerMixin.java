package dev.swiftly.mixin;

import dev.swiftly.SwiftlyConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleManager.class)
public abstract class ParticleManagerMixin {
    @Unique private int swiftly$tick;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void swiftly$slowParticles(CallbackInfo ci) {
        if (++swiftly$tick < SwiftlyConfig.particleCycleRate) ci.cancel();
        else swiftly$tick = 0;
    }

    @Inject(method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;", at = @At("HEAD"), cancellable = true)
    private void swiftly$limitDistance(ParticleEffect effect, double x, double y, double z, double vx, double vy, double vz, CallbackInfoReturnable<Particle> cir) {
        Entity camera = MinecraftClient.getInstance().getCameraEntity();
        int distance = SwiftlyConfig.particleDistance;
        if (camera != null && camera.getEntityPos().squaredDistanceTo(x, y, z) > (double) distance * distance) cir.setReturnValue(null);
    }
}