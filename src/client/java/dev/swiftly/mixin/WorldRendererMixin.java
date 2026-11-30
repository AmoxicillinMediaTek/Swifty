package dev.swiftly.mixin;

import dev.swiftly.SwiftlyConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderManager;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.client.render.chunk.ChunkRenderData;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.joml.Vector3fc;

@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
    @Shadow private ChunkBuilder chunkBuilder;
    @Unique private ChunkBuilder.BuiltChunk[] swiftly$selected = new ChunkBuilder.BuiltChunk[0];
    @Unique private double[] swiftly$scores = new double[0];
    @Unique private final java.util.Map<ChunkBuilder.BuiltChunk, Long> swiftly$pendingSorts = new java.util.WeakHashMap<>();
    @Unique private final java.util.Map<ChunkBuilder.BuiltChunk, swiftly$SortPosition> swiftly$lastSorts = new java.util.WeakHashMap<>();
    @Unique private int swiftly$blockEntitiesRendered;

    @WrapOperation(method = "reload()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/BlockRenderLayers;setCutoutLeaves(Z)V"))
    private void swiftly$fastLeafLayer(boolean cutout, Operation<Void> original) {
        original.call(cutout && !SwiftlyConfig.fastLeaves);
    }

    @WrapOperation(method = "reload()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/LeavesBlock;setCutoutLeaves(Z)V"))
    private void swiftly$fastLeafFaces(boolean cutout, Operation<Void> original) {
        original.call(cutout && !SwiftlyConfig.fastLeaves);
    }

    @Inject(method = "fillBlockEntityRenderStates", at = @At("HEAD"))
    private void swiftly$resetBlockEntityCount(CallbackInfo ci) {
        swiftly$blockEntitiesRendered = 0;
    }

    @WrapOperation(method = "fillBlockEntityRenderStates", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/block/entity/BlockEntityRenderManager;getRenderState(Lnet/minecraft/block/entity/BlockEntity;FLnet/minecraft/client/render/command/ModelCommandRenderer$CrumblingOverlayCommand;)Lnet/minecraft/client/render/block/entity/state/BlockEntityRenderState;"))
    private BlockEntityRenderState swiftly$cullBlockEntity(BlockEntityRenderManager manager, BlockEntity blockEntity,
            float tickProgress, ModelCommandRenderer.CrumblingOverlayCommand overlay, Operation<BlockEntityRenderState> original,
            Camera camera) {
        if (SwiftlyConfig.blockEntityCulling) {
            if (swiftly$blockEntitiesRendered >= SwiftlyConfig.blockEntitiesPerFrame) return null;
            BlockPos pos = blockEntity.getPos();
            Vec3d cameraPos = camera.getCameraPos();
            double x = pos.getX() + 0.5 - cameraPos.getX();
            double y = pos.getY() + 0.5 - cameraPos.getY();
            double z = pos.getZ() + 0.5 - cameraPos.getZ();
            double distance = SwiftlyConfig.blockEntityDistance;
            if (x * x + y * y + z * z > distance * distance) return null;
            Vector3fc forward = camera.getHorizontalPlane();
            if (SwiftlyConfig.cullBlockEntitiesBehindCamera && x * forward.x() + y * forward.y() + z * forward.z() < -2.0) return null;
        }
        BlockEntityRenderState state = original.call(manager, blockEntity, tickProgress, overlay);
        if (state != null) swiftly$blockEntitiesRendered++;
        return state;
    }

    @Unique
    private record swiftly$SortPosition(long section, Vec3d camera) {}

    @WrapOperation(method = "scheduleChunkTranslucencySort", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/chunk/ChunkBuilder$BuiltChunk;scheduleSort(Lnet/minecraft/client/render/chunk/ChunkBuilder;)V"))
    private void swiftly$queueSort(ChunkBuilder.BuiltChunk chunk, ChunkBuilder builder, Operation<Void> original) {
        swiftly$pendingSorts.put(chunk, chunk.getSectionPos());
    }

    @Inject(method = "translucencySort", at = @At("TAIL"))
    private void swiftly$submitSorts(Vec3d camera, CallbackInfo ci) {
        if (chunkBuilder == null) return;
        int remaining = SwiftlyConfig.translucentSortsPerFrame;
        double maxDistance = SwiftlyConfig.translucentSortDistance;
        double movement = SwiftlyConfig.translucentSortMovement;
        var iterator = swiftly$pendingSorts.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            ChunkBuilder.BuiltChunk chunk = entry.getKey();
            long section = entry.getValue();
            if (chunk.getSectionPos() != section || !chunk.hasTranslucentLayer()) {
                iterator.remove();
                continue;
            }
            BlockPos center = ChunkSectionPos.from(section).getCenterPos();
            if (camera.squaredDistanceTo(center.getX(), center.getY(), center.getZ()) > maxDistance * maxDistance) {
                iterator.remove();
                continue;
            }
            swiftly$SortPosition last = swiftly$lastSorts.get(chunk);
            if (remaining == 0 || chunk.isCurrentlySorting()
                    || (last != null && last.section() == section && camera.squaredDistanceTo(last.camera()) < movement * movement)) continue;
            chunk.scheduleSort(chunkBuilder);
            swiftly$lastSorts.put(chunk, new swiftly$SortPosition(section, camera));
            iterator.remove();
            remaining--;
        }
    }

    @Inject(method = "updateChunks", at = @At("HEAD"))
    private void swiftly$chooseRebuilds(Camera camera, CallbackInfo ci) {
        int limit = SwiftlyConfig.distantChunksPerFrame;
        if (swiftly$selected.length != limit) {
            swiftly$selected = new ChunkBuilder.BuiltChunk[limit];
            swiftly$scores = new double[limit];
        }
        java.util.Arrays.fill(swiftly$selected, null);
        java.util.Arrays.fill(swiftly$scores, Double.POSITIVE_INFINITY);
        Vec3d position = camera.getCameraPos();
        Vector3fc forward = camera.getHorizontalPlane();
        double radius = SwiftlyConfig.chunkImmediateRadius;
        for (ChunkBuilder.BuiltChunk chunk : ((WorldRenderer) (Object) this).getBuiltChunks()) {
            if (!chunk.needsRebuild() || chunk.needsImportantRebuild()
                    || (chunk.getCurrentRenderData() == ChunkRenderData.HIDDEN && !chunk.shouldBuild())) continue;
            BlockPos center = ChunkSectionPos.from(chunk.getSectionPos()).getCenterPos();
            double x = center.getX() - position.getX();
            double y = center.getY() - position.getY();
            double z = center.getZ() - position.getZ();
            double distance = x * x + y * y + z * z;
            if (distance <= radius * radius) continue;
            double score = distance;
            if (SwiftlyConfig.deferChunksBehindCamera && x * forward.x() + y * forward.y() + z * forward.z() < 0) {
                score += 4096.0;
            }
            for (int i = 0; i < limit; i++) {
                if (score < swiftly$scores[i]) {
                    for (int j = limit - 1; j > i; j--) {
                        swiftly$scores[j] = swiftly$scores[j - 1];
                        swiftly$selected[j] = swiftly$selected[j - 1];
                    }
                    swiftly$scores[i] = score;
                    swiftly$selected[i] = chunk;
                    break;
                }
            }
        }
    }

    @WrapOperation(method = "updateChunks", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/chunk/ChunkBuilder$BuiltChunk;needsRebuild()Z"))
    private boolean swiftly$limitRebuilds(ChunkBuilder.BuiltChunk chunk, Operation<Boolean> original, Camera camera) {
        if (!original.call(chunk)) return false;
        if (chunk.needsImportantRebuild()) return true;
        BlockPos center = ChunkSectionPos.from(chunk.getSectionPos()).getCenterPos();
        Vec3d position = camera.getCameraPos();
        double x = center.getX() - position.getX();
        double y = center.getY() - position.getY();
        double z = center.getZ() - position.getZ();
        double radius = SwiftlyConfig.chunkImmediateRadius;
        if (x * x + y * y + z * z <= radius * radius) return true;
        for (ChunkBuilder.BuiltChunk selected : swiftly$selected) {
            if (selected == chunk) return true;
        }
        return false;
    }

    @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
    private void swiftly$skipClouds(CallbackInfo ci) {
        if (SwiftlyConfig.skipClouds) ci.cancel();
    }
}