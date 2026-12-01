package dev.swiftly;

import java.lang.reflect.Array;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * Adds Swiftly's page to Sodium's video settings screen.
 *
 * <p>Sodium ships its configuration API inside the Sodium jar, which is not available on the compile
 * classpath used for this project, so the builders are called through reflection. Every name below
 * matches Sodium's configuration API as published in {@code sodium-fabric-api}; if Sodium renames or
 * removes something the failure is reported by {@link SwiftlyLanguageAdapter} and Sodium simply
 * shows no Swiftly page. The property file written by {@link SwiftlyConfig} stays authoritative, so
 * this screen is a convenience layer only.
 */
final class SwiftlySodiumOptions {
    private static final String OPTION_FLAG = "net.caffeinemc.mods.sodium.api.config.option.OptionFlag";
    private static final String STORAGE_HANDLER = "net.caffeinemc.mods.sodium.api.config.StorageEventHandler";
    private static final String VALUE_FORMATTER = "net.caffeinemc.mods.sodium.api.config.option.ControlValueFormatter";

    private static final String RENDERER_RELOAD = "REQUIRES_RENDERER_RELOAD";
    /**
     * Sodium reloads the resource packs (and rebuilds the renderer) as soon as an option carrying
     * this flag changes, which is how Swiftly's asset-affecting options apply without a restart.
     */
    private static final String ASSET_RELOAD = "REQUIRES_ASSET_RELOAD";
    /**
     * Sodium tells the player to restart the game for options carrying this flag. Reserved for
     * settings that cannot be applied by a renderer or resource reload.
     */
    private static final String GAME_RESTART = "REQUIRES_GAME_RESTART";

    private SwiftlySodiumOptions() {}

    static void register(Object builder) {
        Object chunks = group(builder, "swiftly.group.chunks");
        integer(chunks, builder, "chunk_immediate_radius", 32, 0, 256,
                value -> SwiftlyConfig.chunkImmediateRadius = value, () -> SwiftlyConfig.chunkImmediateRadius);
        integer(chunks, builder, "distant_chunks_per_frame", 4, 1, 128,
                value -> SwiftlyConfig.distantChunksPerFrame = value, () -> SwiftlyConfig.distantChunksPerFrame);
        toggle(chunks, builder, "defer_chunks_behind_camera", true,
                value -> SwiftlyConfig.deferChunksBehindCamera = value, () -> SwiftlyConfig.deferChunksBehindCamera);

        Object sorting = group(builder, "swiftly.group.sorting");
        integer(sorting, builder, "translucent_sort_distance", 24, 1, 256,
                value -> SwiftlyConfig.translucentSortDistance = value, () -> SwiftlyConfig.translucentSortDistance);
        integer(sorting, builder, "translucent_sorts_per_frame", 2, 1, 64,
                value -> SwiftlyConfig.translucentSortsPerFrame = value, () -> SwiftlyConfig.translucentSortsPerFrame);
        integer(sorting, builder, "translucent_sort_movement", 8, 0, 128,
                value -> SwiftlyConfig.translucentSortMovement = value, () -> SwiftlyConfig.translucentSortMovement);

        Object blockEntities = group(builder, "swiftly.group.block_entities");
        toggle(blockEntities, builder, "block_entity_culling", true,
                value -> SwiftlyConfig.blockEntityCulling = value, () -> SwiftlyConfig.blockEntityCulling);
        integer(blockEntities, builder, "block_entity_distance", 26, 1, 256,
                value -> SwiftlyConfig.blockEntityDistance = value, () -> SwiftlyConfig.blockEntityDistance);
        integer(blockEntities, builder, "block_entities_per_frame", 64, 1, 4096,
                value -> SwiftlyConfig.blockEntitiesPerFrame = value, () -> SwiftlyConfig.blockEntitiesPerFrame);
        toggle(blockEntities, builder, "cull_block_entities_behind_camera", true,
                value -> SwiftlyConfig.cullBlockEntitiesBehindCamera = value,
                () -> SwiftlyConfig.cullBlockEntitiesBehindCamera);

        Object particles = group(builder, "swiftly.group.particles");
        integer(particles, builder, "particle_cycle_rate", 4, 1, 20,
                value -> SwiftlyConfig.particleCycleRate = value, () -> SwiftlyConfig.particleCycleRate);
        integer(particles, builder, "particle_distance", 16, 1, 256,
                value -> SwiftlyConfig.particleDistance = value, () -> SwiftlyConfig.particleDistance);

        Object resources = group(builder, "swiftly.group.resources");
        toggle(resources, builder, "quick_resource_packs", true,
                value -> SwiftlyConfig.quickResourcePacks = value, () -> SwiftlyConfig.quickResourcePacks,
                ASSET_RELOAD);

        Object rendering = group(builder, "swiftly.group.rendering");
        toggle(rendering, builder, "fast_leaves", true,
                value -> SwiftlyConfig.fastLeaves = value, () -> SwiftlyConfig.fastLeaves, RENDERER_RELOAD);
        toggle(rendering, builder, "freeze_animations", true,
                value -> SwiftlyConfig.freezeAnimations = value, () -> SwiftlyConfig.freezeAnimations);
        toggle(rendering, builder, "skip_clouds", true,
                value -> SwiftlyConfig.skipClouds = value, () -> SwiftlyConfig.skipClouds);
        toggle(rendering, builder, "skip_entity_shadows", true,
                value -> SwiftlyConfig.skipShadows = value, () -> SwiftlyConfig.skipShadows);
        toggle(rendering, builder, "skip_seasonal_chests", true,
                value -> SwiftlyConfig.skipSeasonalChests = value, () -> SwiftlyConfig.skipSeasonalChests,
                ASSET_RELOAD);
        toggle(rendering, builder, "disable_ambient_occlusion", true,
                value -> SwiftlyConfig.disableAmbientOcclusion = value, () -> SwiftlyConfig.disableAmbientOcclusion,
                RENDERER_RELOAD);

        Object page = call(builder, "createOptionPage");
        page = call(page, "setName", Text.translatable("swiftly.page"));
        page = call(page, "addOptionGroup", chunks);
        page = call(page, "addOptionGroup", sorting);
        page = call(page, "addOptionGroup", blockEntities);
        page = call(page, "addOptionGroup", particles);
        page = call(page, "addOptionGroup", resources);
        page = call(page, "addOptionGroup", rendering);
        call(call(builder, "registerOwnModOptions"), "addPage", page);
    }

    private static Object group(Object builder, String translationKey) {
        return call(call(builder, "createOptionGroup"), "setName", Text.translatable(translationKey));
    }

    private static void toggle(Object group, Object builder, String key, boolean fallback,
            Consumer<Boolean> setter, Supplier<Boolean> getter, String... flags) {
        Object option = call(builder, "createBooleanOption", Identifier.of("swiftly", key));
        option = call(option, "setName", Text.translatable("swiftly.option." + key));
        Function<Boolean, Text> tooltip = value -> Text.translatable("swiftly.option." + key + ".tooltip");
        option = call(option, "setTooltip", tooltip);
        option = call(option, "setStorageHandler", storageHandler());
        option = call(option, "setBinding", setter, getter);
        option = call(option, "setDefaultValue", fallback);
        if (flags.length > 0) {
            option = call(option, "setFlags", optionFlags(flags));
        }
        call(group, "addOption", option);
    }

    private static void integer(Object group, Object builder, String key, int fallback, int min, int max,
            Consumer<Integer> setter, Supplier<Integer> getter) {
        Object option = call(builder, "createIntegerOption", Identifier.of("swiftly", key));
        option = call(option, "setName", Text.translatable("swiftly.option." + key));
        Function<Integer, Text> tooltip = value -> Text.translatable("swiftly.option." + key + ".tooltip");
        option = call(option, "setTooltip", tooltip);
        option = call(option, "setStorageHandler", storageHandler());
        option = call(option, "setBinding", setter, getter);
        option = call(option, "setDefaultValue", fallback);
        option = call(option, "setRange", min, max, 1);
        option = call(option, "setValueFormatter", valueFormatter());
        call(group, "addOption", option);
    }

    private static Object storageHandler() {
        return proxy(STORAGE_HANDLER, args -> {
            SwiftlyConfig.save();
            return null;
        });
    }

    private static Object valueFormatter() {
        return proxy(VALUE_FORMATTER, args -> Text.literal(String.valueOf(args[0])));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object optionFlags(String... names) {
        Class<?> flagType = type(OPTION_FLAG);
        Object flags = Array.newInstance(flagType, names.length);
        for (int index = 0; index < names.length; index++) {
            Array.set(flags, index, Enum.valueOf((Class) flagType, names[index]));
        }
        return flags;
    }

    private static Object proxy(String interfaceName, Function<Object[], Object> body) {
        Class<?> interfaceType = type(interfaceName);
        InvocationHandler handler = (instance, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                switch (method.getName()) {
                    case "equals":
                        return instance == args[0];
                    case "hashCode":
                        return System.identityHashCode(instance);
                    default:
                        return "Swiftly";
                }
            }
            return body.apply(args == null ? new Object[0] : args);
        };
        return Proxy.newProxyInstance(interfaceType.getClassLoader(), new Class<?>[] {interfaceType}, handler);
    }

    private static Class<?> type(String className) {
        try {
            return Class.forName(className, false, SwiftlySodiumOptions.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Sodium is missing " + className, e);
        }
    }

    private static Object call(Object target, String name, Object... arguments) {
        Method method = find(target.getClass(), name, arguments);
        try {
            if (!method.canAccess(target)) {
                method.setAccessible(true);
            }
            return method.invoke(target, arguments);
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException("Sodium " + method.getName() + " failed", e);
        }
    }

    private static Method find(Class<?> owner, String name, Object[] arguments) {
        Method candidate = null;
        for (Method method : owner.getMethods()) {
            if (!method.getName().equals(name) || method.getParameterCount() != arguments.length) {
                continue;
            }
            if (candidate == null) {
                candidate = method;
            }
            Class<?>[] parameters = method.getParameterTypes();
            boolean assignable = true;
            for (int index = 0; index < parameters.length && assignable; index++) {
                assignable = box(parameters[index]).isInstance(arguments[index]);
            }
            if (assignable) {
                return method;
            }
        }
        if (candidate == null) {
            throw new IllegalStateException("Sodium " + owner.getName() + " has no " + name + "/" + arguments.length);
        }
        return candidate;
    }

    private static Class<?> box(Class<?> type) {
        if (type == int.class) return Integer.class;
        if (type == boolean.class) return Boolean.class;
        if (type == long.class) return Long.class;
        if (type == double.class) return Double.class;
        if (type == float.class) return Float.class;
        if (type == short.class) return Short.class;
        if (type == byte.class) return Byte.class;
        if (type == char.class) return Character.class;
        return type;
    }
}