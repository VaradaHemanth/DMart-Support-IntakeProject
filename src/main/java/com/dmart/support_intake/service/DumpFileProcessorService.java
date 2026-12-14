package com.dmart.support_intake.service;

import com.dmart.support_intake.dto.EventRequest;
import com.dmart.support_intake.entity.AuditLog;
import com.dmart.support_intake.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class DumpFileProcessorService {

    private final EventService eventService;
    private final AuditLogRepository auditLogRepository;

    public DumpFileProcessorService(EventService eventService, AuditLogRepository auditLogRepository) {
        this.eventService = eventService;
        this.auditLogRepository = auditLogRepository;
    }

    public void processDumpFile(String projectCode, String filePath) {
        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String line;
            int lineNum = 0;
            while ((line = br.readLine()) != null) {
                lineNum++;
                line = line.trim();
                if (line.isEmpty()) continue;

                evaluateLine(projectCode, line, "DUMP_LINE_" + lineNum);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void evaluateLine(String projectCode, String rawText, String sourceId) {
        // 1. Filter: Check whether the line is non-issue noise
        if (isNoiseOrNonIssue(rawText)) {
            // FIXED: Now saves noise / non-issue lines to DB with is_issue = false and explicit reason
            AuditLog auditLog = new AuditLog();
            auditLog.setProjectCode(projectCode);
            auditLog.setSourceChannel("DUMP_FILE");
            auditLog.setSourceId(sourceId);
            auditLog.setSubject(rawText.length() > 100 ? rawText.substring(0, 100) : rawText);
            auditLog.setIssue(false);
            auditLog.setClassificationTier("DUMP_NOISE_FILTER");
            auditLog.setClassificationReason("Filtered out: Identified as automation report, empty line, or non-issue noise.");
            auditLog.setAuditStatus("IGNORED");
            auditLogRepository.save(auditLog);
            return; 
        }

        // 2. Map data to the EventRequest DTO
        EventRequest request = new EventRequest();
        request.setProjectCode(projectCode);
        request.setSourceChannel("DUMP_FILE");
        request.setSourceId(sourceId);
        request.setSubject(rawText.length() > 100 ? rawText.substring(0, 100) : rawText);
        request.setBodyText(rawText);
        request.setNode(extractNode(rawText));
        
        if (rawText.toUpperCase().contains("WMS EXCEPTION")) {
            request.setIntegrationName("AEL_receivePickPackUpdateWMS"); 
            request.setErrorCode("ERR_WMS");
        } else if (rawText.toUpperCase().contains("PUTTAWAY")) {
            request.setIntegrationName("PUTTAWAY_ERROR");
            request.setErrorCode("ERR_PUTTAWAY");
        } else {
            request.setIntegrationName("DMART_DEFAULT_INTEGRATION");
            request.setErrorCode("ERR_GENERAL");
        }

        request.setEnv("PROD");
        request.setOrderNo("ORD-DUMP-01");

        // 3. Send payload for processing and database auditing
        eventService.processEvent(request);
    }

    private boolean isNoiseOrNonIssue(String text) {
        String upper = text.toUpperCase();
        // Filter out non-issue noise like '(no subject)' or automation reports
        if (text.equals("(no subject)") || upper.contains("STER-1051 AUTOMATION") || text.length() < 5) {
            return true;
        }
        return false;
    }

    private String extractNode(String text) {
        Pattern pattern = Pattern.compile("\\b([A-Z]{3}0)\\b");
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return "UNKNOWN_NODE";
    }
}