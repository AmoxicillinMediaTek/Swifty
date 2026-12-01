package dev.swiftly;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.resource.ResourceType;

/**
 * Sorted index of the entries of one zipped resource pack.
 *
 * <p>The index stores entry <em>names</em>, never {@link ZipEntry} instances, because a pack can be
 * closed and reopened between reloads and a stale entry would hand out an archive handle that no
 * longer works. Building it costs a single walk over the archive, which is the same walk vanilla
 * repeats for every namespace, directory and pack on every reload.
 *
 * <p>Packs can serve files from {@code overlay_<n>/} directories. The overlay that is active is
 * chosen by the game, so the index cannot know it; instead each name is stored twice: the key drops
 * a leading {@code overlay_<n>/} segment, and the value keeps the name the archive really has. A
 * lookup therefore answers with every entry that could match, and vanilla's own prefix check, which
 * runs on the real names, discards the entries of inactive overlays. That keeps this class free of
 * any knowledge of pack internals and makes the result a superset of what vanilla would visit.
 */
public final class SwiftlyPackIndex {
    /** Separates the normalized key from the original name inside the sorted set. */
    private static final char SEPARATOR = '\u0000';
    private static final char LAST_CHARACTER = Character.MAX_VALUE;
    private static final String OVERLAY_PREFIX = "overlay_";

    private final TreeSet<String> names = new TreeSet<>();
    private final Map<String, Set<String>> namespaces = new HashMap<>();

    private SwiftlyPackIndex() {}

    /**
     * Reads every entry name of {@code archive} once.
     *
     * @throws RuntimeException if the archive cannot be read; the caller falls back to vanilla
     */
    public static SwiftlyPackIndex build(ZipFile archive) {
        SwiftlyPackIndex index = new SwiftlyPackIndex();
        Enumeration<? extends ZipEntry> entries = archive.entries();
        while (entries.hasMoreElements()) {
            index.add(entries.nextElement().getName());
        }
        return index;
    }

    private void add(String name) {
        String normalized = stripOverlay(name);
        int first = normalized.indexOf('/');
        int second = first < 0 ? -1 : normalized.indexOf('/', first + 1);
        if (second < 0) {
            // Pack metadata such as pack.mcmeta or pack.png is never a resource.
            return;
        }
        this.names.add(normalized + SEPARATOR + name);
        this.namespaces.computeIfAbsent(normalized.substring(0, first), key -> new HashSet<>())
                .add(normalized.substring(first + 1, second));
    }

    /**
     * Returns the archive entries that can match {@code type/namespace/path}, in the same form vanilla
     * expects: real entry names, directories included. Entries that cannot match are not visited.
     */
    public Enumeration<? extends ZipEntry> entries(ZipFile archive, ResourceType type, String namespace,
            String path) {
        String prefix = type.getDirectory() + "/" + namespace + "/";
        if (!path.isEmpty()) {
            prefix = prefix + path + "/";
        }
        List<ZipEntry> matches = new ArrayList<>();
        for (String key : this.names.subSet(prefix, prefix + LAST_CHARACTER)) {
            ZipEntry entry = archive.getEntry(key.substring(key.indexOf(SEPARATOR) + 1));
            if (entry != null) {
                matches.add(entry);
            }
        }
        return Collections.enumeration(matches);
    }

    /** Namespaces this pack provides for {@code type}, across the pack root and every overlay. */
    public Set<String> namespaces(ResourceType type) {
        Set<String> known = this.namespaces.get(type.getDirectory());
        return known == null ? Set.of() : Collections.unmodifiableSet(known);
    }

    /**
     * Drops a leading {@code overlay_<n>/} segment. Overlay directories only ever exist at the pack
     * root, so a resource path that happens to contain {@code overlay_2} further down keeps it.
     */
    private static String stripOverlay(String name) {
        if (!name.startsWith(OVERLAY_PREFIX)) {
            return name;
        }
        int slash = name.indexOf('/');
        if (slash < 0 || slash == OVERLAY_PREFIX.length()) {
            return name;
        }
        for (int index = OVERLAY_PREFIX.length(); index < slash; index++) {
            if (!Character.isDigit(name.charAt(index))) {
                return name;
            }
        }
        return slash + 1 < name.length() ? name.substring(slash + 1) : "";
    }
}