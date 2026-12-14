package com.dmart.support_intake.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "audit_logs")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "project_code", nullable = false)
    private String projectCode;

    @Column(name = "source_channel", nullable = false)
    private String sourceChannel;

    @Column(name = "source_id")
    private String sourceId;

    @Column(name = "subject", length = 500)
    private String subject;

    @Column(name = "is_issue", nullable = false)
    private boolean isIssue; // true = Issue, false = Non-Issue/Noise

    @Column(name = "classification_tier")
    private String classificationTier;

    @Column(name = "classification_reason", columnDefinition = "TEXT")
    private String classificationReason;

    @Column(name = "matched_pattern")
    private String matchedPattern;

    @Column(name = "audit_status", nullable = false)
    private String auditStatus; // PROCESSED, IGNORED

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getProjectCode() { return projectCode; }
    public void setProjectCode(String projectCode) { this.projectCode = projectCode; }
    public String getSourceChannel() { return sourceChannel; }
    public void setSourceChannel(String sourceChannel) { this.sourceChannel = sourceChannel; }
    public String getSourceId() { return sourceId; }
    public void setSourceId(String sourceId) { this.sourceId = sourceId; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public boolean isIssue() { return isIssue; }
    public void setIssue(boolean issue) { isIssue = issue; }
    public String getClassificationTier() { return classificationTier; }
    public void setClassificationTier(String classificationTier) { this.classificationTier = classificationTier; }
    public String getClassificationReason() { return classificationReason; }
    public void setClassificationReason(String classificationReason) { this.classificationReason = classificationReason; }
    public String getMatchedPattern() { return matchedPattern; }
    public void setMatchedPattern(String matchedPattern) { this.matchedPattern = matchedPattern; }
    public String getAuditStatus() { return auditStatus; }
    public void setAuditStatus(String auditStatus) { this.auditStatus = auditStatus; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}