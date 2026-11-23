package dev.manoj.jirato.pr.model;

public class FileChangeSpec {

    private String filePath;
    private FileChange.ChangeType changeType;
    private String description;
    private String content;

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public FileChange.ChangeType getChangeType() {
        return changeType;
    }

    public void setChangeType(FileChange.ChangeType changeType) {
        this.changeType = changeType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
