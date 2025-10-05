package com.example.urlshortner.DTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UrlShortenEvent {
    private String shortCode;
    private String longUrl;
    private Long userId;
}