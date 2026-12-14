package com.dmart.support_intake.controller;

import com.dmart.support_intake.dto.EventRequest;
import com.dmart.support_intake.dto.EventResponse;
import com.dmart.support_intake.service.EventService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/webhooks/gchat")
public class GoogleChatWebhookController {

    private static final Logger log = LoggerFactory.getLogger(GoogleChatWebhookController.class);
    
    private final EventService eventService;

    public GoogleChatWebhookController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> handleGoogleChatWebhook(
            @RequestBody(required = false) Map<String, Object> payload, 
            @RequestParam(required = false) String rawText) {
        
        Map<String, Object> responseMap = new HashMap<>();
        try {
            String text = "";
            String senderName = "GCHAT_USER";

            // Fallback if payload is null or sent as raw format text via parameters
            if (payload == null || payload.isEmpty()) {
                if (rawText != null && !rawText.trim().isEmpty()) {
                    text = rawText;
                } else {
                    responseMap.put("status", HttpStatus.BAD_REQUEST.value());
                    responseMap.put("result", "ERROR");
                    responseMap.put("message", "Request body is empty or invalid JSON.");
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(responseMap);
                }
            } else if (payload.containsKey("message") && payload.get("message") instanceof Map) {
                // Handling nested Google Chat JSON format
                Map<String, Object> message = (Map<String, Object>) payload.get("message");
                text = (String) message.getOrDefault("text", "");
                if (message.containsKey("sender") && message.get("sender") instanceof Map) {
                    Map<String, Object> sender = (Map<String, Object>) message.get("sender");
                    senderName = (String) sender.getOrDefault("displayName", "GCHAT_USER");
                }
            } else {
                // Handling flat JSON payload (e.g., {"text": "...", "senderName": "..."})
                text = (String) payload.getOrDefault("text", "");
                senderName = (String) payload.getOrDefault("senderName", "GCHAT_USER");
            }

            if (text == null || text.trim().isEmpty()) {
                responseMap.put("status", HttpStatus.BAD_REQUEST.value());
                responseMap.put("result", "ERROR");
                responseMap.put("message", "Extracted text payload is empty.");
                return ResponseEntity.badRequest().body(responseMap);
            }

            // Parse raw Google Chat string into EventRequest DTO
            EventRequest request = parseChatToEventRequest(text, senderName);

            // Process event through EventService (handles classification, database persistence, deduplication, and Jira comments)
            EventResponse eventResponse = eventService.processEvent(request);

            // Handle Unregistered / Ignored Signatures
            if ("IGNORED_UNREGISTERED".equals(eventResponse.getStatus())) {
                log.warn("Google Chat event ignored due to unregistered signature. Integration: {}, ErrorCode: {}", 
                        request.getIntegrationName(), request.getErrorCode());
                responseMap.put("status", HttpStatus.UNPROCESSABLE_ENTITY.value());
                responseMap.put("result", "IGNORED_UNREGISTERED");
                responseMap.put("message", "Event dropped: No matching signature registry entry found.");
                return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(responseMap);
            }

            // Handle Duplicate Events (comment automatically added to Jira inside EventService)
            if (eventResponse.isDuplicate()) {
                log.warn("Duplicate event detected from Google Chat. Jira Issue: {}", eventResponse.getJiraKey());
                responseMap.put("status", HttpStatus.CONFLICT.value());
                responseMap.put("result", "DUPLICATE");
                responseMap.put("jiraKey", eventResponse.getJiraKey());
                responseMap.put("occurrenceCount", eventResponse.getOccurrenceCount());
                responseMap.put("message", "Duplicate record found. A tracking comment has been added to the existing Jira ticket.");
                return ResponseEntity.status(HttpStatus.CONFLICT).body(responseMap);
            }

            // Handle Successfully Created New Tickets
            log.info("Successfully processed Google Chat event. Created Jira Issue: {}", eventResponse.getJiraKey());
            responseMap.put("status", HttpStatus.OK.value());
            responseMap.put("result", "SUCCESS");
            responseMap.put("jiraKey", eventResponse.getJiraKey());
            responseMap.put("occurrenceCount", eventResponse.getOccurrenceCount());
            responseMap.put("message", "Event acknowledged and new Jira ticket created successfully.");
            return ResponseEntity.ok(responseMap);

        } catch (Exception e) {
            log.error("Failed to process Google Chat webhook payload", e);
            responseMap.put("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
            responseMap.put("result", "ERROR");
            responseMap.put("message", "Error processing payload: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(responseMap);
        }
    }

    private EventRequest parseChatToEventRequest(String text, String senderName) {
        EventRequest request = new EventRequest();
        request.setSourceChannel("GOOGLE_CHAT");
        request.setSourceId(senderName);
        request.setSubject("Chat Alert: " + (text.length() > 30 ? text.substring(0, 30) + "..." : text));
        request.setBodyText(text);

        request.setIntegrationName(extractParam(text, "IntegrationName", "DMART_DEFAULT_INTEGRATION"));
        request.setNode(extractParam(text, "Node", "GCHAT_NODE"));
        request.setErrorCode(extractParam(text, "ErrorCode", "ERR_GCHAT_ALERT"));
        request.setEnv(extractParam(text, "Env", "PROD"));
        request.setOrderNo(extractParam(text, "OrderNo", "ORD-2026-LOCAL"));

        return request;
    }

    private String extractParam(String text, String key, String defaultValue) {
        try {
            Pattern pattern = Pattern.compile("(?i)\\b" + key + "\\s*[:=]\\s*([A-Za-z0-9_-]+)");
            Matcher matcher = pattern.matcher(text);
            if (matcher.find()) {
                String val = matcher.group(1).trim();
                if (!val.isEmpty()) {
                    return val;
                }
            }
        } catch (Exception ignored) {}
        return defaultValue;
    }
}