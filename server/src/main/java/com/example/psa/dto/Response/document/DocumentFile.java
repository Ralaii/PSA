package com.example.psa.dto.response.document;

public record DocumentFile(
        String fileName,
        byte[] bytes
) {
}
