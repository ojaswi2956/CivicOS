package com.civicos.api.dto;

public class CitizenNotificationResponse {

    private Long id;
    private Long issueId;
    private String issueTitle;
    private String type;
    private String status;
    private String createdAt;
    private String readAt;

    public CitizenNotificationResponse(
            Long id,
            Long issueId,
            String issueTitle,
            String type,
            String status,
            String createdAt,
            String readAt
    ) {
        this.id = id;
        this.issueId = issueId;
        this.issueTitle = issueTitle;
        this.type = type;
        this.status = status;
        this.createdAt = createdAt;
        this.readAt = readAt;
    }

    public Long getId() {
        return id;
    }

    public Long getIssueId() {
        return issueId;
    }

    public String getIssueTitle() {
        return issueTitle;
    }

    public String getType() {
        return type;
    }

    public String getStatus() {
        return status;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getReadAt() {
        return readAt;
    }
}
