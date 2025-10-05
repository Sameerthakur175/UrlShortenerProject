package com.example.urlshortner.Service;

import com.example.urlshortner.DTO.UrlShortenEvent;
import com.example.urlshortner.Exception.UrlNotFoundException;
import com.example.urlshortner.Kafka.KafkaProducerService;
import com.example.urlshortner.Models.UrlMapping;
import com.example.urlshortner.Models.User;
import com.example.urlshortner.Repository.UrlMappingRepository;
import com.example.urlshortner.Repository.UserRepository; // New dependency
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.concurrent.TimeUnit;
@Service
public class UrlShortenerService {

    private static final Logger log = LoggerFactory.getLogger(UrlShortenerService.class);

    private final StringRedisTemplate redisTemplate;
    private final UrlMappingRepository urlMappingRepository;
    private final UserRepository userRepository;
    private final ShortCodeGenerator shortCodeGenerator;
    private final KafkaProducerService kafkaProducerService;

    @Value("${app.url-shortener.base-domain}")
    private String baseDomain;

    public UrlShortenerService(StringRedisTemplate redisTemplate,
                               UrlMappingRepository urlMappingRepository,
                               UserRepository userRepository,
                               ShortCodeGenerator shortCodeGenerator,
                               KafkaProducerService kafkaProducerService) {
        this.redisTemplate = redisTemplate;
        this.urlMappingRepository = urlMappingRepository;
        this.userRepository = userRepository;
        this.shortCodeGenerator = shortCodeGenerator;
        this.kafkaProducerService = kafkaProducerService;
    }


    public String shortenUrl(String longUrl, Long userId) {
        String shortCode;
        int attempts = 0;
        final int MAX_ATTEMPTS = 5;

        do {
            shortCode = shortCodeGenerator.generateShortCode();
            attempts++;
            if (attempts > MAX_ATTEMPTS) {
                log.error("Failed to generate unique short code after {} attempts. Consider revising generator or short code length.", MAX_ATTEMPTS);
                throw new IllegalStateException("Could not generate a unique short code.");
            }
        } while (redisTemplate.opsForValue().get(shortCode) != null || urlMappingRepository.findByShortCode(shortCode).isPresent());


        redisTemplate.opsForValue().set(shortCode, longUrl, 7, TimeUnit.DAYS);


        UrlShortenEvent event = new UrlShortenEvent(shortCode, longUrl, userId);
        kafkaProducerService.publishUrlShortenEvent(event);

        log.info("URL shortened by user {}: {} -> {}{}", userId != null ? userId : "anonymous", longUrl, baseDomain, shortCode);
        return shortCode;
    }


    public String getLongUrl(String shortCode) {
        String longUrl = redisTemplate.opsForValue().get(shortCode);

        if (longUrl != null) {
            log.debug("Found URL for short code {} in Redis.", shortCode);
            return longUrl;
        }

        log.debug("URL for short code {} not found in Redis. Fetching from database...", shortCode);

        Optional<UrlMapping> urlMappingOptional = urlMappingRepository.findByShortCode(shortCode);

        if (urlMappingOptional.isPresent()) {
            UrlMapping urlMapping = urlMappingOptional.get();
            longUrl = urlMapping.getLongUrl();


            redisTemplate.opsForValue().set(shortCode, longUrl, 7, TimeUnit.DAYS);
            log.info("Found URL for short code {} in database, cached in Redis.", shortCode);

            return longUrl;
        }

        log.warn("Short code '{}' not found in Redis or database.", shortCode);
        throw new UrlNotFoundException("URL for short code '" + shortCode + "' not found.");
    }
}
