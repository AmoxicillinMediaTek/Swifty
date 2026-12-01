package dev.swiftly;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.resource.ResourceType;
import net.minecraft.resource.ZipResourcePack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * In-memory index over the entries of a single zipped resource pack.
 *
 * <p>Vanilla answers every {@code getNamespaces} and {@code findResources} call by walking the
 * complete entry list of the pack archive, so loading a pack with tens of thousands of files costs
 * one full scan per namespace and per directory that is queried. The index sorts the names it finds
 * once, which turns each of those queries into a {@link TreeSet#subSet} range lookup that only
 * visits the entries that can possibly match.
 *
 * <p>The index deliberately keeps plain entry names instead of {@link ZipEntry} instances so it
 * never holds on to state that becomes stale when a pack is closed and reopened.
 */
public final class SwiftlyPackIndex {
    private static final Logger LOGGER = LoggerFactory.getLogger("Swiftly");
    private static final Pattern NAMESPACE = Pattern.compile("[a-z0-9_.-]+");
    private static final Pattern OVERLAY_DIRECTORY = Pattern.compile("overlay_[0-9]+");

    private final String root;
    private final TreeSet<String> entries;
    private final Map<String, Set<String>> namespaces;

    private SwiftlyPackIndex(String root, TreeSet<String> entries, Map<String, Set<String>> namespaces) {
        this.root = root;
        this.entries = entries;
        Map<String, Set<String>> immutable = new HashMap<>();
        namespaces.forEach((type, values) -> immutable.put(type, Collections.unmodifiableSet(values)));
        this.namespaces = Map.copyOf(immutable);
    }

    /**
     * Builds the index for one pack instance, or returns {@code null} when the archive cannot be
     * inspected (for example because a future Minecraft version moved the backing fields).
     */
    public static SwiftlyPackIndex build(Object pack) {
        try {
            Object overlay = field(ZipResourcePack.class, "overlay").get(pack);
            String root = overlay instanceof String name && !name.isEmpty() ? name + "/" : "";
            ZipFile zipFile = openZipFile(pack);
            if (zipFile == null) {
                return null;
            }
            TreeSet<String> entries = new TreeSet<>();
            Map<String, Set<String>> namespaces = new HashMap<>();
            Enumeration<? extends ZipEntry> all = zipFile.entries();
            while (all.hasMoreElements()) {
                ZipEntry entry = all.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }
                String name = entry.getName();
                String type;
                String namespace;
                if (root.isEmpty()) {
                    String[] parts = name.split("/", 3);
                    if (parts.length < 2 || OVERLAY_DIRECTORY.matcher(parts[0]).matches()) {
                        continue;
                    }
                    type = parts[0];
                    namespace = parts[1];
                } else {
                    if (!name.startsWith(root)) {
                        continue;
                    }
                    String[] parts = name.split("/", 4);
                    if (parts.length < 3) {
                        continue;
                    }
                    type = parts[1];
                    namespace = parts[2];
                }
                if (NAMESPACE.matcher(namespace).matches()) {
                    namespaces.computeIfAbsent(type, key -> new HashSet<>()).add(namespace);
                }
                entries.add(name);
            }
            return new SwiftlyPackIndex(root, entries, namespaces);
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.warn("Swiftly: could not index a zipped resource pack, keeping vanilla lookups: {}", e.toString());
            return null;
        }
    }

    /**
     * Returns only the entries below {@code type/namespace/path}, which is exactly the subset that
     * vanilla would have kept after filtering the full entry list.
     */
    public Enumeration<? extends ZipEntry> entries(ZipFile zipFile, ResourceType type, String namespace, String path) {
        String prefix = this.root + type.getDirectory() + "/" + namespace + "/" + path + "/";
        List<ZipEntry> matched = new ArrayList<>();
        for (String name : this.entries.subSet(prefix, prefix + Character.MAX_VALUE)) {
            ZipEntry entry = zipFile.getEntry(name);
            if (entry != null) {
                matched.add(entry);
            }
        }
        return Collections.enumeration(matched);
    }

    public Set<String> namespaces(ResourceType type) {
        return this.namespaces.getOrDefault(type.getDirectory(), Set.of());
    }

    private static ZipFile openZipFile(Object pack) throws ReflectiveOperationException {
        Object wrapper = field(ZipResourcePack.class, "zipFile").get(pack);
        if (wrapper == null) {
            return null;
        }
        Method open = wrapper.getClass().getDeclaredMethod("open");
        open.setAccessible(true);
        Object zipFile = open.invoke(wrapper);
        return zipFile instanceof ZipFile file ? file : null;
    }

    private static Field field(Class<?> owner, String name) throws NoSuchFieldException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
}