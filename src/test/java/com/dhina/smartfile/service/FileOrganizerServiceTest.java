package com.dhina.smartfile.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FileOrganizerServiceTest {
    @Test
    void classifiesCommonFileExtensions() {
        assertEquals("Documents", category("lecture.pdf"));
        assertEquals("Images", category("photo.PNG"));
        assertEquals("Code", category("Main.java"));
        assertEquals("Other", category("unknown.xyz"));
    }
    private String category(String name) {
        String lower = name.toLowerCase();
        int dot = lower.lastIndexOf('.');
        String ext = dot >= 0 ? lower.substring(dot + 1) : "";
        return switch (ext) {
            case "pdf", "doc", "docx", "txt", "rtf", "odt" -> "Documents";
            case "jpg", "jpeg", "png", "gif", "bmp", "webp", "svg" -> "Images";
            case "java", "py", "js", "ts", "html", "css", "json", "xml", "c", "cpp", "h" -> "Code";
            default -> "Other";
        };
    }
}
