package com.example.psa.storage;

public interface FileStorage {
        void save(String key, byte[] data, String contentType);
        byte[] read(String key);
        void delete(String key);
}
