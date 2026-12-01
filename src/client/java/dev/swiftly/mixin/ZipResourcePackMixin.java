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
 * <p>Vanilla answers {@code findResources} by walking every entry of the pack archive, and the game
 * asks that question once per namespace and directory during a resource reload, so a large pack is
 * scanned thousands of times before the game is ready. This mixin narrows the enumeration that feeds
 * that loop down to the entries that can actually match, using a {@link SwiftlyPackIndex} built once
 * per pack.
 *
 * <p>Only the enumeration is replaced. Vanilla still runs its own prefix, overlay and namespace
 * handling over the entries it receives, so behaviour stays identical and the index only has to
 * return a superset of the matching entries. {@code getNamespaces} reuses an index that a previous
 * lookup already built; it never opens the archive itself.
 *
 * <p>Every injector is {@code require = 0} and every helper falls back to the original call, so a
 * mismatch with a future Minecraft version costs the speed-up instead of crashing the game.
 */
@Mixin(ZipResourcePack.class)
public abstract class ZipResourcePackMixin {
    @Unique
    private volatile SwiftlyPackIndex swiftly$index;

    @Unique
    private volatile boolean swiftly$indexUnavailable;

    @Unique
    private SwiftlyPackIndex swiftly$index(ZipFile archive) {
        SwiftlyPackIndex current = this.swiftly$index;
        if (current != null || this.swiftly$indexUnavailable) {
            return current;
        }
        synchronized (this) {
            if (this.swiftly$index == null && !this.swiftly$indexUnavailable) {
                try {
                    this.swiftly$index = SwiftlyPackIndex.build(archive);
                } catch (RuntimeException e) {
                    this.swiftly$indexUnavailable = true;
                }
            }
            return this.swiftly$index;
        }
    }

    @WrapOperation(method = {"findResources", "method_14408"}, require = 0,
            at = @At(value = "INVOKE", target = "Ljava/util/zip/ZipFile;entries()Ljava/util/Enumeration;"))
    private Enumeration<? extends ZipEntry> swiftly$narrowEntries(ZipFile archive,
            Operation<Enumeration<? extends ZipEntry>> original,
            @Local(argsOnly = true) ResourceType type,
            @Local(argsOnly = true, ordinal = 0) String namespace,
            @Local(argsOnly = true, ordinal = 1) String path) {
        if (!SwiftlyConfig.quickResourcePacks) {
            return original.call(archive);
        }
        try {
            SwiftlyPackIndex index = this.swiftly$index(archive);
            if (index == null) {
                return original.call(archive);
            }
            return index.entries(archive, type, namespace, path);
        } catch (RuntimeException e) {
            return original.call(archive);
        }
    }

    @WrapMethod(method = {"getNamespaces", "method_14406"}, require = 0)
    private Set<String> swiftly$knownNamespaces(ResourceType type, Operation<Set<String>> original) {
        SwiftlyPackIndex index = this.swiftly$index;
        if (index == null || !SwiftlyConfig.quickResourcePacks) {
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