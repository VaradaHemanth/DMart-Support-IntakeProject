//Multi channel end points testing purpose 
//package com.dmart.support_intake.controller;
//
//import com.dmart.support_intake.service.EmailNotificationService;
//import com.dmart.support_intake.service.EventService;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.*;
//
//import java.util.Map;
//
//@RestController
//@RequestMapping("/api/webhooks/jira")
//public class JiraWebhookController {
//
//    private static final Logger log = LoggerFactory.getLogger(JiraWebhookController.class);
//
//    private final EventService eventService;
//    private final EmailNotificationService emailNotificationService;
//
//    public JiraWebhookController(EventService eventService, EmailNotificationService emailNotificationService) {
//        this.eventService = eventService;
//        this.emailNotificationService = emailNotificationService;
//    }
//
//    @PostMapping
//    public ResponseEntity<String> handleJiraWebhook(@RequestBody Map<String, Object> payload) {
//        try {
//            log.info("Received Jira Webhook payload: {}", payload);
//
//            if (payload.containsKey("issue")) {
//                Map<String, Object> issue = (Map<String, Object>) payload.get("issue");
//                String jiraKey = (String) issue.get("key");
//
//                Map<String, Object> fields = (Map<String, Object>) issue.get("fields");
//                if (fields != null) {
//                    // 1. Extract Status Name
//                    String statusName = null;
//                    if (fields.containsKey("status") && fields.get("status") instanceof Map) {
//                        Map<String, Object> statusObj = (Map<String, Object>) fields.get("status");
//                        statusName = (String) statusObj.get("name");
//                    }
//
//                    // 2. Extract Assignee Email
//                    String assigneeEmail = null;
//                    if (fields.containsKey("assignee") && fields.get("assignee") instanceof Map) {
//                        Map<String, Object> assigneeObj = (Map<String, Object>) fields.get("assignee");
//                        assigneeEmail = (String) assigneeObj.get("emailAddress");
//                        if (assigneeEmail == null) {
//                            assigneeEmail = (String) assigneeObj.get("name"); // Fallback check
//                        }
//                    }
//
//                    log.info("Parsed Jira Webhook -> Issue Key: {}, Status: {}, Assignee Email: {}", jiraKey, statusName, assigneeEmail);
//
//                    // 3. Update database status if status is present
//                    if (statusName != null) {
//                        boolean updated = eventService.updateStatusFromJira(jiraKey, statusName);
//                        if (updated) {
//                            log.info("Database status successfully updated for {} to: {}", jiraKey, statusName);
//                        } else {
//                            log.warn("Database status update returned false for issue: {}", jiraKey);
//                        }
//                    }
//
//                    // 4. Send email to assigned person if email is available
//                    if (assigneeEmail != null && !assigneeEmail.isEmpty() && statusName != null) {
//                        emailNotificationService.sendStatusChangeNotification(assigneeEmail, jiraKey, statusName);
//                    } else {
//                        log.warn("Skipped email notification. Assignee email is null/empty or status is null for issue: {}", jiraKey);
//                    }
//                }
//            }
//            return ResponseEntity.ok("Webhook received and processed.");
//        } catch (Exception e) {
//            log.error("Failed to process Jira webhook", e);
//            return ResponseEntity.badRequest().body("Error processing Jira webhook.");
//        }
//    }
//}