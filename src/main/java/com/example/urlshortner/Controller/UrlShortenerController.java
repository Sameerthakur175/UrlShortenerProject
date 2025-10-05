package com.example.urlshortner.Controller;

import com.example.urlshortner.DTO.ShortenRequest;
import com.example.urlshortner.DTO.UrlShortenEvent;
import com.example.urlshortner.Exception.UrlNotFoundException;
import com.example.urlshortner.Security.UserDetailsImpl;
import com.example.urlshortner.Service.UrlShortenerService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.view.RedirectView;

import java.net.MalformedURLException;
import java.net.URL;

@RestController
public class UrlShortenerController {

    private final UrlShortenerService urlShortenerService;

    @Value("${app.url-shortener.base-domain}")
    private String baseDomain;

    public UrlShortenerController(UrlShortenerService urlShortenerService) {
        this.urlShortenerService = urlShortenerService;
    }


    @PostMapping("/api/v1/shorten")
    public ResponseEntity<String> shortenUrl(@RequestBody ShortenRequest request) {
        String longUrl = request.getLongUrl();

        if (longUrl == null || longUrl.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Long URL cannot be empty.");
        }
        try {
            new URL(longUrl);
        } catch (MalformedURLException e) {
            return ResponseEntity.badRequest().body("Invalid URL format: " + longUrl);
        }


        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Long userId = null;
        if (authentication != null && authentication.getPrincipal() instanceof UserDetailsImpl) {
            UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
            userId = userDetails.getId();
        } else {

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("User not authenticated for shortening URL.");
        }

        String shortCode = urlShortenerService.shortenUrl(longUrl, userId);
        return ResponseEntity.ok(baseDomain + shortCode);
    }


    @GetMapping("/{shortCode}")
    public RedirectView redirectToOriginalUrl(@PathVariable String shortCode) {
        try {
            String longUrl = urlShortenerService.getLongUrl(shortCode);
            RedirectView redirectView = new RedirectView();
            redirectView.setUrl(longUrl);
            redirectView.setStatusCode(HttpStatus.FOUND);
            return redirectView;
        } catch (UrlNotFoundException e) {
            RedirectView redirectView = new RedirectView();
            redirectView.setUrl(baseDomain + "404");
            redirectView.setStatusCode(HttpStatus.NOT_FOUND);
            return redirectView;
        }
    }

    @GetMapping("/404")
    public String notFoundPage() {
        return "<html><body><h1>404 - Shortened URL Not Found</h1><p>The URL you are looking for does not exist or has expired.</p></body></html>";
    }

    @ExceptionHandler(UrlNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleUrlNotFound(UrlNotFoundException ex) {
        return ex.getMessage();
    }
}
