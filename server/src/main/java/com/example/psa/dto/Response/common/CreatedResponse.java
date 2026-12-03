package com.example.psa.dto.response.common;

import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

public record CreatedResponse(UUID id) {
    public static ResponseEntity<CreatedResponse> of(UUID id) {
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(id)
                .toUri();
        return ResponseEntity.created(location).body(new CreatedResponse(id));
    }
}
