package com.sportfield.database;

import java.nio.file.*;

public final class AppPaths {
    private AppPaths() {}

    public static Path dataDirectory() {
        String override = System.getProperty("sportfield.dataDir");
        if (override != null) return Path.of(override).toAbsolutePath().normalize();
        try {
            Path location =
                    Path.of(
                            AppPaths.class
                                    .getProtectionDomain()
                                    .getCodeSource()
                                    .getLocation()
                                    .toURI());
            for (Path p = location; p != null; p = p.getParent()) {
                if (Files.isDirectory(p.resolve("libs")) && Files.isDirectory(p.resolve("src")))
                    return p.resolve("data");
            }
        } catch (java.net.URISyntaxException e) {
            throw new IllegalStateException(e);
        }
        return Path.of(System.getProperty("user.home"), ".sportfield-booking");
    }

    public static Path photo(String path) {
        Path file = Path.of(path);
        return file.isAbsolute() ? file : dataDirectory().resolve(file);
    }
}
