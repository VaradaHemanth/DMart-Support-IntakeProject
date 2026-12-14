

// Note: We centralized the application purpose and implemented this service though it isn't currently in use.
//package com.dmart.support_intake.service;
//
//import com.dmart.support_intake.dto.EventRequest;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.kafka.annotation.KafkaListener;
//import org.springframework.stereotype.Service;
//
//@Service
//public class EventConsumer {
//
//    private static final Logger log = LoggerFactory.getLogger(EventConsumer.class);
//    private final EventService eventService;
//
//    public EventConsumer(EventService eventService) {
//        this.eventService = eventService;
//    }
//
//    @KafkaListener(topics = "support-events-topic", groupId = "support-intake-group")
//    public void consumeEvent(EventRequest request) {
//        try {
//            if (request == null) {
//                log.warn("Received null event payload from Kafka topic.");
//                return;
//            }
//
//            log.info("Consuming event from Kafka for integration: {} on node: {}", 
//                    request.getIntegrationName(), request.getNode());
//            
//            // Delegates to your core processing service (handles deduplication, DB save, and Jira sync)
//            eventService.processEvent(request);
//            
//            log.info("Successfully processed Kafka event for integration: {}", request.getIntegrationName());
//            
//        } catch (Exception e) {
//            log.error("Error processing event from Kafka consumer for integration: {}", 
//                    request != null ? request.getIntegrationName() : "UNKNOWN", e);
//            // Optional: Depending on your error strategy, you can let it throw 
//            // to trigger Spring Kafka's retry/DLQ mechanism, or catch it here 
//            // to prevent the consumer loop from stalling on poison-pill messages.
//        }
//    }
//}