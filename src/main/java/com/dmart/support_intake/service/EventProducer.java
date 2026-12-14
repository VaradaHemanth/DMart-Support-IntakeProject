
// Note: We centralized the application purpose and implemented this service though it isn't currently in use.
//package com.dmart.support_intake.service;
//
//import com.dmart.support_intake.dto.EventRequest;
//import org.springframework.kafka.core.KafkaTemplate;
//import org.springframework.stereotype.Service;
//
//@Service
//public class EventProducer {
//
//    private static final String TOPIC = "support-events-topic";
//    private final KafkaTemplate<String, EventRequest> kafkaTemplate;
//
//    public EventProducer(KafkaTemplate<String, EventRequest> kafkaTemplate) {
//        this.kafkaTemplate = kafkaTemplate;
//    }
//
//    public void sendEvent(EventRequest request) {
//        kafkaTemplate.send(TOPIC, request.getIntegrationName(), request);
//    }
//}