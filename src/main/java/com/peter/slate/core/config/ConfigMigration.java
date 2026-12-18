package com.peter.slate.core.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;

/** Copies old settings without changing originals or overwriting Slate preferences. */
public final class ConfigMigration {
    private static final String OLD_NAME = "peterutils";

    private ConfigMigration() { }

    public static void migrate(Path config) throws IOException {
        if (!Files.isDirectory(config, LinkOption.NOFOLLOW_LINKS)) return;
        try (var entries = Files.list(config)) {
            for (Path source : entries.toList()) {
                String name = source.getFileName().toString();
                if (name.equals(OLD_NAME) || name.startsWith(OLD_NAME + "-")
                    || name.equals(OLD_NAME + ".json")) {
                    copyMissing(source, config.resolve("slate" + name.substring(OLD_NAME.length())));
                }
            }
        }
    }

    private static void copyMissing(Path source, Path target) throws IOException {
        if (Files.isSymbolicLink(source) || Files.isSymbolicLink(target)) return;
        if (Files.isDirectory(source, LinkOption.NOFOLLOW_LINKS)) {
            if (Files.exists(target) && !Files.isDirectory(target)) return;
            Files.createDirectories(target);
            try (var entries = Files.list(source)) {
                for (Path child : entries.toList()) copyMissing(child, target.resolve(child.getFileName()));
            }
        } else if (Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS)
            && !Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
            Files.copy(source, target);
        }
    }
}
