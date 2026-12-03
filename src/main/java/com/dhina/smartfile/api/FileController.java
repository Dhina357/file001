package com.dhina.smartfile.api;

import com.dhina.smartfile.service.FileOrganizerService;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

@RestController
@RequestMapping("/api")
public class FileController {
    private final FileOrganizerService organizer;
    public FileController(FileOrganizerService organizer) { this.organizer = organizer; }

    @GetMapping("/scan")
    public List<FileOrganizerService.FileSuggestion> scan(@RequestParam String folder) throws IOException {
        return organizer.scan(Path.of(folder));
    }
    @PostMapping("/approve")
    public void approve(@RequestBody FileOrganizerService.FileSuggestion suggestion) throws IOException {
        organizer.approve(suggestion);
    }
    @PostMapping("/undo")
    public void undo() throws IOException { organizer.undoLatest(); }
    @GetMapping("/history")
    public List<FileOrganizerService.Operation> history() { return organizer.history(); }
}
