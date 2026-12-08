package com.example.psa.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/** Supabase Storage bucket: only when app.storage.type=supabase (e.g. the hosted demo). */
@Service
@ConditionalOnProperty(name = "app.storage.type", havingValue = "supabase")
public class SupabaseFileStorage implements FileStorage {
    private final RestClient client;
    private final String bucket;

    public SupabaseFileStorage(
            @Value("${app.storage.supabase.url}") String url,
            @Value("${app.storage.supabase.service-key}") String key,
            @Value("${app.storage.supabase.bucket}") String bucket) {
        this.bucket = bucket;
        this.client = RestClient.builder()
                .baseUrl(url + "/storage/v1")
                .defaultHeader("Authorization", "Bearer " + key)
                .defaultHeader("apikey", key)
                .build();
    }

    @Override
    public void save(String key, byte[] data, String contentType) {
        client.post().uri("/object/{b}/{k}", bucket, key)
                .contentType(MediaType.parseMediaType(contentType))
                .body(data).retrieve().toBodilessEntity();
    }

    @Override
    public byte[] read(String key) {
        return client.get().uri("/object/authenticated/{b}/{k}", bucket, key)
                .retrieve().body(byte[].class);
    }

    @Override
    public void delete(String key) {
        client.delete().uri("/object/{b}/{k}", bucket, key).retrieve().toBodilessEntity();
    }
}