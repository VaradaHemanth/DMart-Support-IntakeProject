
//Note: Interact with email while upadte the jira we received the mails
//package com.dmart.support_intake.service;
//
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.mail.SimpleMailMessage;
//import org.springframework.mail.javamail.JavaMailSender;
//import org.springframework.stereotype.Service;
//
//@Service
//public class EmailNotificationService {
//
//    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);
//
//    private final JavaMailSender mailSender;
//
//    public EmailNotificationService(JavaMailSender mailSender) {
//        this.mailSender = mailSender;
//    }
//
//    public void sendStatusChangeNotification(String toEmail, String jiraKey, String newStatus) {
//        try {
//            log.info("Preparing to send status update email to: {} for issue: {}", toEmail, jiraKey);
//
//            SimpleMailMessage message = new SimpleMailMessage();
//            message.setTo(toEmail);
//            message.setSubject("Jira Status Update: " + jiraKey + " is now " + newStatus);
//            message.setText("Hello,\n\nThe status of Jira issue " + jiraKey + " has been updated to: " + newStatus + ".\n\nPlease check the dashboard for more details.\n\nRegards,\nDMart Support Intake System");
//            
//            mailSender.send(message);
//            log.info("Successfully sent status update email to: {}", toEmail);
//        } catch (Exception e) {
//            log.error("FAILED to send status change email to {}: {}", toEmail, e.getMessage(), e);
//        }
//    }
//}