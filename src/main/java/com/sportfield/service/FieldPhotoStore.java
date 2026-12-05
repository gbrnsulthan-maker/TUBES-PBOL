package com.sportfield.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;

public final class FieldPhotoStore {
    private static final long MAX_PHOTO_BYTES = 2L * 1024 * 1024;
    private static final Path APP_ROOT = Path.of(System.getProperty("user.dir"))
            .toAbsolutePath().normalize();
    private static final Path UPLOAD_DIRECTORY = APP_ROOT.resolve("uploads").resolve("fields");

    private FieldPhotoStore() {
    }

    public static String persist(String photoPath) throws IOException {
        if (photoPath == null || photoPath.isBlank()) return "";

        Path selected = Path.of(photoPath);
        if (!selected.isAbsolute()) {
            Path resolved = APP_ROOT.resolve(selected).normalize();
            if (!resolved.startsWith(APP_ROOT)) {
                throw new IOException("Path foto lapangan tidak valid.");
            }
            return APP_ROOT.relativize(resolved).toString().replace('\\', '/');
        }

        Path source = selected.toAbsolutePath().normalize();
        if (source.startsWith(APP_ROOT)) {
            return APP_ROOT.relativize(source).toString().replace('\\', '/');
        }
        if (!Files.isRegularFile(source)) {
            throw new IOException("File foto lapangan tidak ditemukan.");
        }
        if (Files.size(source) > MAX_PHOTO_BYTES) {
            throw new IOException("Ukuran foto lapangan melebihi 2 MB.");
        }

        String fileName = source.getFileName().toString();
        int extensionIndex = fileName.lastIndexOf('.');
        String extension = extensionIndex < 0
                ? "" : fileName.substring(extensionIndex + 1).toLowerCase(Locale.ROOT);
        if (!extension.equals("jpg") && !extension.equals("jpeg") && !extension.equals("png")) {
            throw new IOException("Format foto harus JPG atau PNG.");
        }

        Files.createDirectories(UPLOAD_DIRECTORY);
        Path destination = UPLOAD_DIRECTORY.resolve(UUID.randomUUID() + "." + extension);
        Files.copy(source, destination, StandardCopyOption.COPY_ATTRIBUTES);
        return APP_ROOT.relativize(destination).toString().replace('\\', '/');
    }
}
