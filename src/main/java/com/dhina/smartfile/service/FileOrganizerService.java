package com.dhina.smartfile.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import java.util.stream.Stream;

@Service
public class FileOrganizerService {
    public record FileSuggestion(String fileName, String category, String destination, String source) {}
    public record Operation(long id, String originalPath, String destinationPath, String status, String createdAt) {}

    private final JdbcTemplate jdbc;
    public FileOrganizerService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public List<FileSuggestion> scan(Path folder) throws IOException {
        Path root = validateFolder(folder);
        try (Stream<Path> paths = Files.list(root)) {
            return paths.filter(Files::isRegularFile)
                    .filter(p -> !isInsideManagedCategory(p, root))
                    .map(p -> {
                        String category = categoryFor(p);
                        Path destination = root.resolve("SmartFile").resolve(category).resolve(p.getFileName());
                        return new FileSuggestion(p.getFileName().toString(), category, destination.toString(), p.toString());
                    }).sorted(Comparator.comparing(FileSuggestion::fileName, String.CASE_INSENSITIVE_ORDER)).toList();
        }
    }

    public void approve(FileSuggestion suggestion) throws IOException {
        Path source = Path.of(suggestion.source()).toAbsolutePath().normalize();
        Path root = source.getParent();
        Path allowedRoot = root;
        if (!Files.isRegularFile(source)) throw new IOException("The source file no longer exists.");
        Path destination = Path.of(suggestion.destination()).toAbsolutePath().normalize();
        Path expectedDestination = allowedRoot.resolve("SmartFile")
                .resolve(categoryFor(source)).resolve(source.getFileName()).normalize();
        if (!destination.equals(expectedDestination)) {
            throw new IOException("The proposed destination does not match the file's suggested category.");
        }
        if (Files.exists(destination)) throw new FileAlreadyExistsException("Destination already exists: " + destination);
        Files.createDirectories(destination.getParent());
        String now = Instant.now().toString();
        jdbc.update("INSERT INTO file_operations(original_path,destination_path,status,created_at) VALUES(?,?,?,?)",
                source.toString(), destination.toString(), "PREPARED", now);
        long id = Objects.requireNonNull(jdbc.queryForObject("SELECT last_insert_rowid()", Long.class));
        try {
            Files.move(source, destination);
            jdbc.update("UPDATE file_operations SET status='COMPLETED', completed_at=? WHERE id=?", Instant.now().toString(), id);
        } catch (IOException ex) {
            jdbc.update("UPDATE file_operations SET status='FAILED' WHERE id=?", id);
            throw ex;
        }
    }

    public void undoLatest() throws IOException {
        List<Operation> rows = jdbc.query("SELECT id,original_path,destination_path,status,created_at FROM file_operations WHERE status='COMPLETED' ORDER BY id DESC LIMIT 1",
                (rs, n) -> new Operation(rs.getLong("id"), rs.getString("original_path"), rs.getString("destination_path"), rs.getString("status"), rs.getString("created_at")));
        if (rows.isEmpty()) throw new IOException("There is no completed move to undo.");
        Operation op = rows.get(0);
        Path source = Path.of(op.destinationPath());
        Path destination = Path.of(op.originalPath());
        if (!Files.exists(source)) throw new IOException("Moved file is missing; cannot undo safely.");
        if (Files.exists(destination)) throw new FileAlreadyExistsException("Original location is occupied; refusing to overwrite it.");
        Files.createDirectories(destination.getParent());
        Files.move(source, destination);
        jdbc.update("UPDATE file_operations SET status='UNDONE' WHERE id=?", op.id());
    }

    public List<Operation> history() {
        return jdbc.query("SELECT id,original_path,destination_path,status,created_at FROM file_operations ORDER BY id DESC LIMIT 200",
                (rs, n) -> new Operation(rs.getLong("id"), rs.getString("original_path"), rs.getString("destination_path"), rs.getString("status"), rs.getString("created_at")));
    }

    private Path validateFolder(Path folder) throws IOException {
        Path root = folder.toAbsolutePath().normalize();
        if (!Files.isDirectory(root)) throw new IOException("Choose an existing folder.");
        return root;
    }
    private boolean isInsideManagedCategory(Path file, Path root) {
        return file.startsWith(root.resolve("SmartFile"));
    }
    private String categoryFor(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        String ext = dot >= 0 ? name.substring(dot + 1) : "";
        return switch (ext) {
            case "pdf", "doc", "docx", "txt", "rtf", "odt" -> "Documents";
            case "xls", "xlsx", "csv" -> "Spreadsheets";
            case "ppt", "pptx" -> "Presentations";
            case "jpg", "jpeg", "png", "gif", "bmp", "webp", "svg" -> "Images";
            case "mp4", "mkv", "mov", "avi" -> "Videos";
            case "mp3", "wav", "aac", "flac" -> "Audio";
            case "zip", "rar", "7z", "tar", "gz" -> "Archives";
            case "java", "py", "js", "ts", "html", "css", "json", "xml", "c", "cpp", "h" -> "Code";
            default -> "Other";
        };
    }
}
