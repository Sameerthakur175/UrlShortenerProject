package com.example.urlshortner.DTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ShortenRequest {

    @NotBlank(message = "Long URL cannot be blank")
    private String longUrl;


}
