package com.dmart.support_intake.service;

import com.dmart.support_intake.dto.EventRequest;
import com.dmart.support_intake.dto.EventResponse;
import com.dmart.support_intake.entity.AuditLog;
import com.dmart.support_intake.entity.Incident;
import com.dmart.support_intake.repository.AuditLogRepository;
import com.dmart.support_intake.repository.IncidentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
public class EventService {

    private static final Logger log = LoggerFactory.getLogger(EventService.class);

    private final SignatureService signatureService;
    private final ClassificationService classificationService;
    private final JiraService jiraService;
    private final IncidentRepository incidentRepository;
    private final AuditLogRepository auditLogRepository;

    public EventService(
            SignatureService signatureService,
            ClassificationService classificationService,
            JiraService jiraService,
            IncidentRepository incidentRepository,
            AuditLogRepository auditLogRepository
    ) {
        this.signatureService = signatureService;
        this.classificationService = classificationService;
        this.jiraService = jiraService;
        this.incidentRepository = incidentRepository;
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public EventResponse processEvent(EventRequest request) {
        Instant now = Instant.now();

        // --- 1. FALSE CASE HANDLING: Stamped in Audit Logs ---
        if (!request.isIssue()) {
            AuditLog auditLog = new AuditLog();
            auditLog.setProjectCode(request.getProjectCode());
            auditLog.setSourceChannel(request.getSourceChannel());
            auditLog.setSourceId(request.getSourceId());
            auditLog.setSubject(request.getSubject());
            auditLog.setIssue(false);
            auditLog.setClassificationTier("ATTACHMENT_FILTER_RULE");
            auditLog.setClassificationReason(request.getClassificationReason() != null ? 
                request.getClassificationReason() : "Skipped (False Case): Evaluated as non-issue noise.");
            auditLog.setAuditStatus("IGNORED");
            auditLogRepository.save(auditLog);

            log.info("Recorded false/noise case in audit_logs: '{}'", request.getSubject());
            return new EventResponse("IGNORED_NOISE", null, false, 0);
        }

        // --- 2. TRUE CASE HANDLING: Valid Incidents & Jira Creation ---
        String signatureHash = signatureService.generateSignature(request);
        Optional<Incident> existingIncident = incidentRepository.findBySignatureHash(signatureHash);

        if (existingIncident.isPresent()) {
            Incident incident = existingIncident.get();

            if (incident.getClassifierTier() == null || incident.getClassifierTier().trim().isEmpty()) {
                incident.setClassifierTier(classificationService.classify(request));
            }

            int newCount = incident.getOccurrenceCount() + 1;
            incident.setOccurrenceCount(newCount);
            incident.setLastDetectedAt(now);
            incidentRepository.save(incident);

            // Also record duplicate true case in audit logs
            AuditLog auditLog = new AuditLog();
            auditLog.setProjectCode(request.getProjectCode());
            auditLog.setSourceChannel(request.getSourceChannel());
            auditLog.setSourceId(request.getSourceId());
            auditLog.setSubject(request.getSubject());
            auditLog.setIssue(true);
            auditLog.setClassificationTier(incident.getClassifierTier());
            auditLog.setClassificationReason("Duplicate incident occurrence incremented to " + newCount);
            auditLog.setAuditStatus("PROCESSED_DUPLICATE");
            auditLogRepository.save(auditLog);

            String comment = String.format("Duplicate error detected again on node '%s' for Order '%s' at %s. Total occurrences: %d",
                    request.getNode(), request.getOrderNo(), now.toString(), newCount);

            try {
                jiraService.addComment(incident.getJiraKey(), comment);
            } catch (Exception e) {
                log.warn("Failed to append duplicate comment to Jira Issue {}: {}", incident.getJiraKey(), e.getMessage());
            }

            return new EventResponse("DUPLICATE_UPDATED", incident.getJiraKey(), true, newCount);
        } else {
            String classifierTier = classificationService.classify(request);
            
            String jiraKey = null;
            try {
                jiraKey = jiraService.createJiraIssue(request, classifierTier);
            } catch (Exception e) {
                log.error("Jira issue creation failed, proceeding with local DB save. Error: {}", e.getMessage());
                jiraKey = "JIRA_SYNC_FAILED";
            }

            Incident newIncident = new Incident();
            newIncident.setProjectCode(request.getProjectCode());
            newIncident.setSignatureHash(signatureHash);
            newIncident.setJiraKey(jiraKey);
            newIncident.setIntegrationName(request.getIntegrationName());
            newIncident.setNode(request.getNode());
            newIncident.setErrorCode(request.getErrorCode());
            newIncident.setEnv(request.getEnv());
            newIncident.setOrderNo(request.getOrderNo());
            newIncident.setStatus("OPEN");
            newIncident.setStatusChangedAt(now);
            newIncident.setClassifierTier(classifierTier);
            newIncident.setFirstDetectedAt(now);
            newIncident.setLastDetectedAt(now);
            newIncident.setOccurrenceCount(1);

            incidentRepository.save(newIncident);

            // Record successful true case in audit logs so it is visible in DB tables
            AuditLog auditLog = new AuditLog();
            auditLog.setProjectCode(request.getProjectCode());
            auditLog.setSourceChannel(request.getSourceChannel());
            auditLog.setSourceId(request.getSourceId());
            auditLog.setSubject(request.getSubject());
            auditLog.setIssue(true);
            auditLog.setClassificationTier(classifierTier);
            auditLog.setClassificationReason(request.getClassificationReason() != null ? 
                request.getClassificationReason() : "Successfully created Incident and Jira issue: " + jiraKey);
            auditLog.setAuditStatus("PROCESSED");
            auditLogRepository.save(auditLog);

            log.info("Successfully processed True Case and saved to incidents & audit_logs: '{}'", request.getSubject());
            return new EventResponse("JIRA_CREATED", jiraKey, false, 1);
        }
    }

    @Transactional
    public boolean updateStatusFromJira(String jiraKey, String newStatus) {
        if (jiraKey == null || newStatus == null) {
            return false;
        }

        Optional<Incident> incidentOpt = incidentRepository.findByJiraKey(jiraKey);
        if (incidentOpt.isPresent()) {
            Incident incident = incidentOpt.get();
            if (incident.getStatus() == null || !incident.getStatus().equalsIgnoreCase(newStatus)) {
                incident.setStatus(newStatus.toUpperCase());
                incident.setStatusChangedAt(Instant.now());
                incidentRepository.save(incident);
                return true;
            }
        }
        return false;
    }
}