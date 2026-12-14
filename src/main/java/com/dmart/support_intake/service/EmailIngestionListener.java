package com.dmart.support_intake.service;

import com.dmart.support_intake.dto.EventRequest;
import com.dmart.support_intake.entity.AuditLog;
import com.dmart.support_intake.repository.AuditLogRepository;
import jakarta.mail.*;
import jakarta.mail.search.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Properties;

@Service
public class EmailIngestionListener {

    private static final Logger log = LoggerFactory.getLogger(EmailIngestionListener.class);

    @Value("${email.imap.host}")
    private String host;

    @Value("${email.imap.port}")
    private String port;

    @Value("${email.imap.username}")
    private String username;

    @Value("${email.imap.password}")
    private String password;

    private static final String DEFAULT_PROJECT_CODE = "DMART";

    private final EventService eventService;
    private final EmailPayloadTransformer payloadTransformer;
    private final AuditLogRepository auditLogRepository;

    public EmailIngestionListener(EventService eventService, 
                                EmailPayloadTransformer payloadTransformer,
                                AuditLogRepository auditLogRepository) {
        this.eventService = eventService;
        this.payloadTransformer = payloadTransformer;
        this.auditLogRepository = auditLogRepository;
    }

    @Scheduled(fixedDelayString = "${email.imap.poll-rate-ms:30000}")
    public void pollInbox() {
        Properties properties = new Properties();
        properties.put("mail.store.protocol", "imaps");
        properties.put("mail.imaps.host", host);
        properties.put("mail.imaps.port", port);
        properties.put("mail.imaps.ssl.enable", "true");

        Store store = null;
        Folder inbox = null;

        try {
            Session session = Session.getInstance(properties);
            store = session.getStore("imaps");
            store.connect(host, username, password);

            inbox = store.getFolder("INBOX");
            inbox.open(Folder.READ_WRITE);

            SearchTerm unreadTerm = new FlagTerm(new Flags(Flags.Flag.SEEN), false);
            long currentMillis = System.currentTimeMillis();
            Date thirtySecondsAgo = new Date(currentMillis - (60 * 1000));
            SearchTerm recentTerm = new ReceivedDateTerm(ComparisonTerm.GE, thirtySecondsAgo);

            SearchTerm searchTerm = new AndTerm(unreadTerm, recentTerm);
            Message[] messages = inbox.search(searchTerm);

            for (Message message : messages) {
                String subject = message.getSubject() != null ? message.getSubject() : "(no subject)";
                String senderAddress = "EMAIL_UNKNOWN";
                try {
                    Address[] senders = message.getFrom();
                    if (senders != null && senders.length > 0) {
                        senderAddress = senders[0].toString();
                    }
                } catch (Exception ignored) {}
                
                try {
                    // --- Step 1: Check for Text File Attachments & Process Line-by-Line (Both True & False cases) ---
                    List<EventRequest> attachmentEvents = payloadTransformer.transformEmailAttachmentsToEvents(message, DEFAULT_PROJECT_CODE);
                    
                    if (attachmentEvents != null && !attachmentEvents.isEmpty()) {
                        log.info("Found text file attachment with {} lines in email: '{}'. Processing...", attachmentEvents.size(), subject);
                        
                        for (EventRequest req : attachmentEvents) {
                            eventService.processEvent(req); // Handles both true (Jira/Incidents) and false (AuditLog)
                        }
                        
                        message.setFlag(Flags.Flag.SEEN, true);
                        continue;
                    }

                    // --- Step 2: Transform Regular Live Email ---
                    EventRequest request = payloadTransformer.transform(message);

                    if (request == null) {
                        log.debug("Skipping email: {}", subject);
                        message.setFlag(Flags.Flag.SEEN, true);
                        continue;
                    }

                    request.setProjectCode(DEFAULT_PROJECT_CODE);

                    // --- Step 3: Process Regular Email Event ---
                    eventService.processEvent(request);
                    log.info("Successfully processed live email: {}", subject);

                    message.setFlag(Flags.Flag.SEEN, true);

                } catch (Exception e) {
                    log.error("Failed to process email message: {}", subject, e);
                    message.setFlag(Flags.Flag.SEEN, true);
                }
            }

        } catch (Exception e) {
            log.error("Error connecting to IMAP server or reading inbox", e);
        } finally {
            try {
                if (inbox != null && inbox.isOpen()) {
                    inbox.close(false);
                }
                if (store != null && store.isConnected()) {
                    store.close();
                }
            } catch (MessagingException me) {
                log.error("Error closing IMAP resources", me);
            }
        }
    }
}