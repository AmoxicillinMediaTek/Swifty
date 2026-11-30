package dev.swiftly;

import java.util.function.Consumer;
import java.util.function.Supplier;
import net.caffeinemc.mods.sodium.api.config.ConfigEntryPoint;
import net.caffeinemc.mods.sodium.api.config.StorageEventHandler;
import net.caffeinemc.mods.sodium.api.config.option.OptionFlag;
import net.caffeinemc.mods.sodium.api.config.structure.BooleanOptionBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.IntegerOptionBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.OptionGroupBuilder;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class SwiftlySodiumConfig implements ConfigEntryPoint {
    private final StorageEventHandler storage = SwiftlyConfig::save;

    @Override
    public void registerConfigLate(ConfigBuilder builder) {
        OptionGroupBuilder chunks = builder.createOptionGroup().setName(Text.translatable("swiftly.group.chunks"));
        chunks.addOption(integer(builder, "chunk_immediate_radius", 32, 0, 256, v -> SwiftlyConfig.chunkImmediateRadius = v, () -> SwiftlyConfig.chunkImmediateRadius));
        chunks.addOption(integer(builder, "distant_chunks_per_frame", 4, 1, 128, v -> SwiftlyConfig.distantChunksPerFrame = v, () -> SwiftlyConfig.distantChunksPerFrame));
        chunks.addOption(toggle(builder, "defer_chunks_behind_camera", true, v -> SwiftlyConfig.deferChunksBehindCamera = v, () -> SwiftlyConfig.deferChunksBehindCamera));

        OptionGroupBuilder sorting = builder.createOptionGroup().setName(Text.translatable("swiftly.group.sorting"));
        sorting.addOption(integer(builder, "translucent_sort_distance", 24, 1, 256, v -> SwiftlyConfig.translucentSortDistance = v, () -> SwiftlyConfig.translucentSortDistance));
        sorting.addOption(integer(builder, "translucent_sorts_per_frame", 2, 1, 64, v -> SwiftlyConfig.translucentSortsPerFrame = v, () -> SwiftlyConfig.translucentSortsPerFrame));
        sorting.addOption(integer(builder, "translucent_sort_movement", 8, 0, 128, v -> SwiftlyConfig.translucentSortMovement = v, () -> SwiftlyConfig.translucentSortMovement));

        OptionGroupBuilder blockEntities = builder.createOptionGroup().setName(Text.translatable("swiftly.group.block_entities"));
        blockEntities.addOption(toggle(builder, "block_entity_culling", true, v -> SwiftlyConfig.blockEntityCulling = v, () -> SwiftlyConfig.blockEntityCulling));
        blockEntities.addOption(integer(builder, "block_entity_distance", 26, 1, 256, v -> SwiftlyConfig.blockEntityDistance = v, () -> SwiftlyConfig.blockEntityDistance));
        blockEntities.addOption(integer(builder, "block_entities_per_frame", 64, 1, 4096, v -> SwiftlyConfig.blockEntitiesPerFrame = v, () -> SwiftlyConfig.blockEntitiesPerFrame));
        blockEntities.addOption(toggle(builder, "cull_block_entities_behind_camera", true, v -> SwiftlyConfig.cullBlockEntitiesBehindCamera = v, () -> SwiftlyConfig.cullBlockEntitiesBehindCamera));

        OptionGroupBuilder particles = builder.createOptionGroup().setName(Text.translatable("swiftly.group.particles"));
        particles.addOption(integer(builder, "particle_cycle_rate", 4, 1, 20, v -> SwiftlyConfig.particleCycleRate = v, () -> SwiftlyConfig.particleCycleRate));
        particles.addOption(integer(builder, "particle_distance", 16, 1, 256, v -> SwiftlyConfig.particleDistance = v, () -> SwiftlyConfig.particleDistance));

        OptionGroupBuilder rendering = builder.createOptionGroup().setName(Text.translatable("swiftly.group.rendering"));
        rendering.addOption(toggle(builder, "fast_leaves", true, v -> SwiftlyConfig.fastLeaves = v, () -> SwiftlyConfig.fastLeaves).setFlags(OptionFlag.REQUIRES_RENDERER_RELOAD));
        rendering.addOption(toggle(builder, "freeze_animations", true, v -> SwiftlyConfig.freezeAnimations = v, () -> SwiftlyConfig.freezeAnimations));
        rendering.addOption(toggle(builder, "skip_clouds", true, v -> SwiftlyConfig.skipClouds = v, () -> SwiftlyConfig.skipClouds));
        rendering.addOption(toggle(builder, "skip_entity_shadows", true, v -> SwiftlyConfig.skipShadows = v, () -> SwiftlyConfig.skipShadows));
        rendering.addOption(toggle(builder, "skip_seasonal_chests", true, v -> SwiftlyConfig.skipSeasonalChests = v, () -> SwiftlyConfig.skipSeasonalChests));
        rendering.addOption(toggle(builder, "disable_ambient_occlusion", true, v -> SwiftlyConfig.disableAmbientOcclusion = v, () -> SwiftlyConfig.disableAmbientOcclusion).setFlags(OptionFlag.REQUIRES_RENDERER_RELOAD));

        builder.registerOwnModOptions().addPage(builder.createOptionPage()
                .setName(Text.translatable("swiftly.page"))
                .addOptionGroup(chunks).addOptionGroup(sorting).addOptionGroup(blockEntities)
                .addOptionGroup(particles).addOptionGroup(rendering));
    }

    private BooleanOptionBuilder toggle(ConfigBuilder builder, String key, boolean defaultValue,
            Consumer<Boolean> setter, Supplier<Boolean> getter) {
        return builder.createBooleanOption(Identifier.of("swiftly", key))
                .setName(Text.translatable("swiftly.option." + key))
                .setTooltip(Text.translatable("swiftly.option." + key + ".tooltip"))
                .setStorageHandler(storage).setBinding(setter, getter).setDefaultValue(defaultValue);
    }

    private IntegerOptionBuilder integer(ConfigBuilder builder, String key, int defaultValue, int min, int max,
            Consumer<Integer> setter, Supplier<Integer> getter) {
        return builder.createIntegerOption(Identifier.of("swiftly", key))
                .setName(Text.translatable("swiftly.option." + key))
                .setTooltip(Text.translatable("swiftly.option." + key + ".tooltip"))
                .setStorageHandler(storage).setBinding(setter, getter).setDefaultValue(defaultValue)
                .setRange(min, max, 1).setValueFormatter(value -> Text.literal(Integer.toString(value)));
    }
}