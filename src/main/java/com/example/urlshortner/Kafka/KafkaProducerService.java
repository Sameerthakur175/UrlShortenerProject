package com.example.urlshortner.Kafka;

import com.example.urlshortner.DTO.UrlShortenEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class KafkaProducerService {

    private static final Logger log = LoggerFactory.getLogger(KafkaProducerService.class);
    private final KafkaTemplate<String, UrlShortenEvent> kafkaTemplate;

    @Value("${app.url-shortener.kafka-topic}")
    private String kafkaTopic;

    public KafkaProducerService(KafkaTemplate<String, UrlShortenEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishUrlShortenEvent(UrlShortenEvent event) {
        log.info("Publishing URL shorten event to Kafka: {}", event);
        kafkaTemplate.send(kafkaTopic, event.getShortCode(), event)
                .whenComplete((result, ex) -> {
                    if (ex == null) {
                        log.debug("Message sent successfully to topic {} with offset {}",
                                result.getRecordMetadata().topic(), result.getRecordMetadata().offset());
                    } else {
                        log.error("Failed to send message: {}", ex.getMessage());
                    }
                });
    }
}
