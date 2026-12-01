package dev.swiftly;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public final class SwiftlyConfig {
    public static int chunkImmediateRadius = 32;
    public static int distantChunksPerFrame = 4;
    public static boolean deferChunksBehindCamera = true;
    public static int translucentSortDistance = 24;
    public static int translucentSortsPerFrame = 2;
    public static int translucentSortMovement = 8;
    public static boolean blockEntityCulling = true;
    public static int blockEntityDistance = 26;
    public static int blockEntitiesPerFrame = 64;
    public static boolean cullBlockEntitiesBehindCamera = true;
    public static boolean fastLeaves = true;
    public static int particleCycleRate = 4;
    public static int particleDistance = 16;
    public static boolean freezeAnimations = true;
    public static boolean skipClouds = true;
    public static boolean skipShadows = true;
    public static boolean skipSeasonalChests = true;
    public static boolean disableAmbientOcclusion = true;
    public static boolean quickResourcePacks = true;

    private SwiftlyConfig() {}

    public static void save() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("swiftly").resolve("swiftly.properties");
        Map<String, String> values = new LinkedHashMap<>();
        values.put("chunk_immediate_radius", Integer.toString(chunkImmediateRadius));
        values.put("distant_chunks_per_frame", Integer.toString(distantChunksPerFrame));
        values.put("defer_chunks_behind_camera", Boolean.toString(deferChunksBehindCamera));
        values.put("translucent_sort_distance", Integer.toString(translucentSortDistance));
        values.put("translucent_sorts_per_frame", Integer.toString(translucentSortsPerFrame));
        values.put("translucent_sort_movement", Integer.toString(translucentSortMovement));
        values.put("block_entity_culling", Boolean.toString(blockEntityCulling));
        values.put("block_entity_distance", Integer.toString(blockEntityDistance));
        values.put("block_entities_per_frame", Integer.toString(blockEntitiesPerFrame));
        values.put("cull_block_entities_behind_camera", Boolean.toString(cullBlockEntitiesBehindCamera));
        values.put("fast_leaves", Boolean.toString(fastLeaves));
        values.put("particle_cycle_rate", Integer.toString(particleCycleRate));
        values.put("particle_distance", Integer.toString(particleDistance));
        values.put("freeze_animations", Boolean.toString(freezeAnimations));
        values.put("skip_clouds", Boolean.toString(skipClouds));
        values.put("skip_entity_shadows", Boolean.toString(skipShadows));
        values.put("skip_seasonal_chests", Boolean.toString(skipSeasonalChests));
        values.put("disable_ambient_occlusion", Boolean.toString(disableAmbientOcclusion));
        values.put("quick_resource_packs", Boolean.toString(quickResourcePacks));
        try {
            Files.createDirectories(file.getParent());
            StringBuilder output = new StringBuilder();
            var knownKeys = java.util.Set.copyOf(values.keySet());
            if (Files.exists(file)) {
                for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    String trimmed = line.trim();
                    int separator = trimmed.indexOf('=');
                    String key = separator < 0 ? "" : trimmed.substring(0, separator).trim();
                    if (!trimmed.startsWith("#") && !trimmed.startsWith("!") && knownKeys.contains(key)) {
                        String value = values.remove(key);
                        if (value != null) output.append(key).append('=').append(value).append('\n');
                        continue;
                    }
                    output.append(line).append('\n');
                }
            }
            values.forEach((key, value) -> output.append(key).append('=').append(value).append('\n'));
            Files.writeString(file, output, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Swiftly: could not save configuration: " + e.getMessage());
        }
    }

    public static void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("swiftly").resolve("swiftly.properties");
        try {
            Files.createDirectories(file.getParent());
            if (Files.notExists(file)) {
                Files.writeString(file, """
                    # Rebuild sections within this distance without the distant budget. Range: 0-256.
                    chunk_immediate_radius=32
                    # Maximum distant section rebuilds scheduled per frame. Range: 1-128.
                    distant_chunks_per_frame=4
                    # Give sections behind the camera a lower scheduling priority.
                    defer_chunks_behind_camera=true
                    # Maximum distance for translucent section sorting. Range: 1-256.
                    translucent_sort_distance=24
                    # Maximum translucent section sorts submitted per frame. Range: 1-64.
                    translucent_sorts_per_frame=2
                    # Minimum camera movement between sorts of a section. Range: 0-128.
                    translucent_sort_movement=8
                    # Cull block entities before extracting their render states.
                    block_entity_culling=true
                    # Maximum block entity distance in blocks. Range: 1-256.
                    block_entity_distance=26
                    # Maximum block entities rendered each frame. Range: 1-4096.
                    block_entities_per_frame=64
                    # Cull block entities behind the camera, allowing a small boundary margin.
                    cull_block_entities_behind_camera=true
                    # Render leaves as solid blocks and omit faces between neighboring leaves.
                    fast_leaves=true
                    # Particle manager updates once per this many game ticks. Range: 1-20.
                    particle_cycle_rate=4
                    # Maximum distance for newly spawned particles in blocks. Range: 1-256.
                    particle_distance=16
                    # Freeze animated atlas sprites, including water, lava and fire.
                    freeze_animations=true
                    # Disable cloud rendering on CPU and GPU.
                    skip_clouds=true
                    # Disable entity blob shadows.
                    skip_entity_shadows=true
                    # Use regular chest textures instead of seasonal textures.
                    skip_seasonal_chests=true
                    # Disable smooth block ambient occlusion.
                    disable_ambient_occlusion=true
                    # Index zipped resource packs once per reload so pack lookups skip scanning every entry.
                    quick_resource_packs=true
                    """, StandardCharsets.UTF_8);
            }
            Properties properties = new Properties();
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
            chunkImmediateRadius = integer(properties, "chunk_immediate_radius", 32, 0, 256);
            distantChunksPerFrame = integer(properties, "distant_chunks_per_frame", 4, 1, 128);
            deferChunksBehindCamera = bool(properties, "defer_chunks_behind_camera", true);
            translucentSortDistance = integer(properties, "translucent_sort_distance", 24, 1, 256);
            translucentSortsPerFrame = integer(properties, "translucent_sorts_per_frame", 2, 1, 64);
            translucentSortMovement = integer(properties, "translucent_sort_movement", 8, 0, 128);
            blockEntityCulling = bool(properties, "block_entity_culling", true);
            blockEntityDistance = integer(properties, "block_entity_distance", 26, 1, 256);
            blockEntitiesPerFrame = integer(properties, "block_entities_per_frame", 64, 1, 4096);
            cullBlockEntitiesBehindCamera = bool(properties, "cull_block_entities_behind_camera", true);
            fastLeaves = bool(properties, "fast_leaves", true);
            particleCycleRate = integer(properties, "particle_cycle_rate", 4, 1, 20);
            particleDistance = integer(properties, "particle_distance", 16, 1, 256);
            freezeAnimations = bool(properties, "freeze_animations", true);
            skipClouds = bool(properties, "skip_clouds", true);
            skipShadows = bool(properties, "skip_entity_shadows", true);
            skipSeasonalChests = bool(properties, "skip_seasonal_chests", true);
            disableAmbientOcclusion = bool(properties, "disable_ambient_occlusion", true);
            quickResourcePacks = bool(properties, "quick_resource_packs", true);
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Swiftly: could not load configuration; using defaults: " + e.getMessage());
        }
    }

    private static int integer(Properties properties, String key, int fallback, int min, int max) {
        try {
            int value = Integer.parseInt(properties.getProperty(key, "").trim());
            return value >= min && value <= max ? value : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static boolean bool(Properties properties, String key, boolean fallback) {
        String value = properties.getProperty(key, "").trim();
        if (value.equalsIgnoreCase("true")) return true;
        if (value.equalsIgnoreCase("false")) return false;
        return fallback;
    }
}