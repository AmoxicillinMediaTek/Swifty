package dev.swiftly.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.swiftly.SwiftlyConfig;
import dev.swiftly.SwiftlyPackIndex;
import java.util.Enumeration;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.resource.ResourceType;
import net.minecraft.resource.ZipResourcePack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Implements the "Quick Resource Packs" option.
 *
 * <p>Vanilla answers every {@code getNamespaces} call and every {@code findResources} call by walking
 * the complete entry list of the pack archive. Those calls happen once per namespace and directory
 * pair during a resource reload, so a pack with many files is scanned thousands of times before the
 * game is ready. This mixin answers both calls from a {@link SwiftlyPackIndex} that is built once per
 * pack, which turns every query into a sorted range lookup.
 *
 * <p>The lookup itself is left to vanilla: only the entry enumeration that feeds it is narrowed
 * down, so the prefix, overlay and namespace handling stay exactly as Minecraft implements them.
 * Every injector uses {@code require = 0} and every helper falls back to the original call, so a
 * mismatch with a future Minecraft version costs the speed-up instead of crashing the game.
 */
@Mixin(ZipResourcePack.class)
public abstract class ZipResourcePackMixin {
    @Unique
    private volatile SwiftlyPackIndex swiftly$index;

    @Unique
    private volatile boolean swiftly$indexUnavailable;

    @Unique
    private SwiftlyPackIndex swiftly$index() {
        SwiftlyPackIndex current = this.swiftly$index;
        if (current != null || this.swiftly$indexUnavailable) {
            return current;
        }
        synchronized (this) {
            if (this.swiftly$index == null && !this.swiftly$indexUnavailable) {
                this.swiftly$index = SwiftlyPackIndex.build(this);
                if (this.swiftly$index == null) {
                    this.swiftly$indexUnavailable = true;
                }
            }
            return this.swiftly$index;
        }
    }

    @WrapOperation(method = {"findResources", "method_14408"}, require = 0,
            at = @At(value = "INVOKE", target = "Ljava/util/zip/ZipFile;entries()Ljava/util/Enumeration;"))
    private Enumeration<? extends ZipEntry> swiftly$narrowEntries(ZipFile zipFile,
            Operation<Enumeration<? extends ZipEntry>> original,
            @Local(argsOnly = true) ResourceType type,
            @Local(argsOnly = true, ordinal = 0) String namespace,
            @Local(argsOnly = true, ordinal = 1) String path) {
        if (!SwiftlyConfig.quickResourcePacks) {
            return original.call(zipFile);
        }
        try {
            SwiftlyPackIndex index = this.swiftly$index();
            if (index == null) {
                return original.call(zipFile);
            }
            return index.entries(zipFile, type, namespace, path);
        } catch (RuntimeException e) {
            return original.call(zipFile);
        }
    }

    @WrapMethod(method = {"getNamespaces", "method_14406"}, require = 0)
    private Set<String> swiftly$knownNamespaces(ResourceType type, Operation<Set<String>> original) {
        if (!SwiftlyConfig.quickResourcePacks) {
            return original.call(type);
        }
        SwiftlyPackIndex index = this.swiftly$index();
        if (index == null) {
            return original.call(type);
        }
        Set<String> known = index.namespaces(type);
        return known.isEmpty() ? original.call(type) : known;
    }

    @Inject(method = "close", at = @At("HEAD"), require = 0)
    private void swiftly$forgetIndex(CallbackInfo info) {
        this.swiftly$index = null;
        this.swiftly$indexUnavailable = false;
    }
}