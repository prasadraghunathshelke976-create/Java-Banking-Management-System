package com.example.bank.storage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Base64;

/** Write-ahead snapshot journal used to recover multi-file balance changes. */
public final class PendingChangesStorage {
    public record Snapshot(byte[] accounts, byte[] transactions) { }

    private final Path file;

    public PendingChangesStorage(Path file) {
        this.file = file.toAbsolutePath().normalize();
    }

    public synchronized boolean exists() {
        return Files.exists(file);
    }

    public synchronized void save(byte[] accounts, byte[] transactions) throws IOException {
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        String contents = Base64.getEncoder().encodeToString(accounts) + "\n"
                + Base64.getEncoder().encodeToString(transactions) + "\n";
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temporary, contents, StandardCharsets.UTF_8);
        try {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public synchronized Snapshot load() throws IOException {
        try {
            String[] lines = Files.readString(file, StandardCharsets.UTF_8).split("\\R", -1);
            if (lines.length != 3 || !lines[2].isEmpty()) {
                throw new IllegalArgumentException("Pending snapshot is incomplete.");
            }
            Base64.Decoder decoder = Base64.getDecoder();
            return new Snapshot(decoder.decode(lines[0]), decoder.decode(lines[1]));
        } catch (RuntimeException exception) {
            throw new IOException("Pending account update is corrupted in " + file, exception);
        }
    }

    public synchronized void clear() throws IOException {
        Files.deleteIfExists(file);
    }
}
