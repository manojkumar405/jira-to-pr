package dev.manoj.jirato.pr.service;

import dev.manoj.jirato.pr.model.FileChange;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

@Service
public class FileSystemService {

    private static final Logger log = LoggerFactory.getLogger(FileSystemService.class);

    public String readFile(Path filePath) throws IOException {
        log.info("Reading file: {}", filePath);
        return Files.readString(filePath);
    }

    public void writeFile(Path filePath, String content) throws IOException {
        log.info("Writing file: {}", filePath);
        Files.createDirectories(filePath.getParent());
        Files.writeString(filePath, content);
    }

    public void deleteFile(Path filePath) throws IOException {
        log.info("Deleting file: {}", filePath);
        Files.deleteIfExists(filePath);
    }

    public String diff(Path filePath) throws IOException {
        log.info("Computing diff for: {}", filePath);
        // TODO: Implement diff using git or external tool
        return "";
    }

    public List<FileChange> getChanges(Path basePath) throws IOException {
        log.info("Getting changes in: {}", basePath);
        List<FileChange> changes = new ArrayList<>();
        // TODO: Implement change detection
        return changes;
    }
}
