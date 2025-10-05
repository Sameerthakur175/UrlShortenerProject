package com.example.urlshortner.Kafka;

import com.example.urlshortner.DTO.UrlShortenEvent;
import com.example.urlshortner.Models.UrlMapping;
import com.example.urlshortner.Models.User;
import com.example.urlshortner.Repository.UrlMappingRepository;
import com.example.urlshortner.Repository.UserRepository; // New dependency
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class KafkaUrlConsumer {

    private static final Logger log = LoggerFactory.getLogger(KafkaUrlConsumer.class);

    private final UrlMappingRepository urlMappingRepository;
    private final UserRepository userRepository;

    public KafkaUrlConsumer(UrlMappingRepository urlMappingRepository,
                            UserRepository userRepository) {
        this.urlMappingRepository = urlMappingRepository;
        this.userRepository = userRepository;
    }


    @KafkaListener(topics = "${app.url-shortener.kafka-topic}", groupId = "${spring.kafka.consumer.group-id}")
    public void consumeUrlShortenEvent(@Payload UrlShortenEvent event) {
        log.info("Kafka consumer received URL mapping for persistence: ShortCode={}, LongURL={}, UserId={}",
                event.getShortCode(), event.getLongUrl(), event.getUserId());

        User user = null;
        if (event.getUserId() != null) {
            Optional<User> userOptional = userRepository.findById(event.getUserId());
            if (userOptional.isPresent()) {
                user = userOptional.get();
            } else {
                log.warn("User with ID {} not found for short code {}. Persisting URL anonymously.", event.getUserId(), event.getShortCode());
            }
        }

        UrlMapping urlMapping = new UrlMapping(event.getShortCode(), event.getLongUrl(), user);

        try {
            urlMappingRepository.save(urlMapping);
            log.info("Successfully persisted URL mapping to database: {} (User ID: {})", urlMapping, event.getUserId());
        } catch (DataIntegrityViolationException e) {
            log.warn("Failed to save URL mapping (likely duplicate short code {}): {}", event.getShortCode(), e.getMessage());
        } catch (Exception e) {
            log.error("Error persisting URL mapping {}: {}", urlMapping, e.getMessage(), e);
        }
    }
}
