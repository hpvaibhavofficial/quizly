package com.example.quizz_appp.service;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory store for extracted document text (PDF/Word) used for multiplayer quiz generation.
 * Entries are keyed by documentId and removed immediately after quiz generation to avoid retaining PDF/data.
 */
@Service
public class DocumentStore {

    private final Map<String, String> store = new ConcurrentHashMap<>();

    public void put(String documentId, String extractedText) {
        if (documentId == null || documentId.isBlank()) {
            throw new IllegalArgumentException("documentId must not be null or blank");
        }
        store.put(documentId, extractedText != null ? extractedText : "");
    }

    public String get(String documentId) {
        return documentId == null ? null : store.get(documentId);
    }

    public void remove(String documentId) {
        if (documentId != null) {
            store.remove(documentId);
        }
    }
}
