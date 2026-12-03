# SmartFile — AI-Powered Automatic File Organizer

**Status: In Development · Phase 1 (safe, approval-based organization)**

SmartFile is a Windows desktop application designed to monitor selected folders, classify files, and organize them safely. The long-term plan adds local document understanding with Apache Tika and Ollama; the first milestone deliberately focuses on reliable file operations before AI is introduced.

## Phase 1 features
- Choose a folder and scan its files.
- Suggest categories from file extensions (Documents, Images, Videos, Audio, Archives, Code, Other).
- Preview proposed destinations before making changes.
- Move only after explicit approval.
- Persist operation history in a local SQLite database.
- Undo a completed move when the original location is available.
- Never automatically delete files or overwrite an existing destination.

## Technology
Java 21 · JavaFX · Spring Boot · SQLite · Maven

## Run
1. Install JDK 21 and Maven.
2. From the project root run `mvn clean javafx:run`.
3. Choose a folder, scan it, review the suggestions, and approve individual moves.

The local REST API listens on `127.0.0.1:8080` only.

## Planned phases
1. **Phase 1:** extension-based classification, approval, move history, undo.
2. **Phase 2:** Apache Tika metadata and text extraction.
3. **Phase 3:** local Ollama integration (Qwen 2.5 3B) for classification and filename suggestions.
4. **Phase 4:** duplicate detection with SHA-256, review queue, richer history and recovery.
5. **Phase 5:** packaging, testing, and Windows installer.

## Safety notes
SmartFile does not delete source files. It refuses destination collisions, validates that selected paths are inside the chosen folder, and records an operation before moving. Keep backups of important files while testing this early version.
