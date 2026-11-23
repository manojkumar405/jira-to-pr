package dev.manoj.jirato.pr.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Service
public class GitService {

    private static final Logger log = LoggerFactory.getLogger(GitService.class);

    public void add(Path basePath, List<String> files) throws IOException, InterruptedException {
        log.info("Adding files to git: {}", files);
        List<String> command = new ArrayList<>();
        command.add("git");
        command.add("-C");
        command.add(basePath.toString());
        command.add("add");
        command.addAll(files);
        runCommand(command);
    }

    public void commit(Path basePath, String message) throws IOException, InterruptedException {
        log.info("Committing with message: {}", message);
        List<String> command = List.of("git", "-C", basePath.toString(), "commit", "-m", message);
        runCommand(command);
    }

    public void push(Path basePath, String branch) throws IOException, InterruptedException {
        log.info("Pushing to branch: {}", branch);
        List<String> command = List.of("git", "-C", basePath.toString(), "push", "origin", branch);
        runCommand(command);
    }

    public void createBranch(Path basePath, String branch) throws IOException, InterruptedException {
        log.info("Creating branch: {}", branch);
        List<String> command = List.of("git", "-C", basePath.toString(), "checkout", "-b", branch);
        runCommand(command);
    }

    public String status(Path basePath) throws IOException, InterruptedException {
        log.info("Getting git status");
        List<String> command = List.of("git", "-C", basePath.toString(), "status", "--porcelain");
        return runCommandOutput(command);
    }

    public String diff(Path basePath) throws IOException, InterruptedException {
        log.info("Getting git diff");
        List<String> command = List.of("git", "-C", basePath.toString(), "diff");
        return runCommandOutput(command);
    }

    private void runCommand(List<String> command) throws IOException, InterruptedException {
        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectErrorStream(true);
        Process process = processBuilder.start();
        process.waitFor();
        if (process.exitValue() != 0) {
            throw new IOException("Git command failed: " + command);
        }
    }

    private String runCommandOutput(List<String> command) throws IOException, InterruptedException {
        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectErrorStream(true);
        Process process = processBuilder.start();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            StringBuilder output = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
            process.waitFor();
            return output.toString();
        }
    }
}
