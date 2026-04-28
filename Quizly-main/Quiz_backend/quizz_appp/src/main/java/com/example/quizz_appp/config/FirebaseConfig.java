package com.example.quizz_appp.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

@Configuration
public class FirebaseConfig {

    private static final Logger log = LoggerFactory.getLogger(FirebaseConfig.class);

    /**
     * Path to Firebase service account JSON (used when FIREBASE_CREDENTIALS_JSON env var is not set).
     * Can be: classpath:filename.json or absolute file path.
     * Leave empty to skip Firebase init when using env var instead.
     */
    @Value("${firebase.service-account-path:}")
    private String serviceAccountPath;

    @PostConstruct
    public void init() throws IOException {
        InputStream stream = null;

        // Option 1: Raw JSON from environment variable (for Railway, production)
        String jsonEnv = System.getenv("FIREBASE_CREDENTIALS_JSON");
        if (jsonEnv != null && !jsonEnv.isBlank()) {
            log.info("Firebase initializing from FIREBASE_CREDENTIALS_JSON environment variable");
            stream = new ByteArrayInputStream(jsonEnv.getBytes(StandardCharsets.UTF_8));
        }
        // Option 2: File or classpath (for local development)
        else if (serviceAccountPath != null && !serviceAccountPath.isBlank()) {
            if (serviceAccountPath.startsWith("classpath:")) {
                String resource = serviceAccountPath.substring("classpath:".length()).trim();
                stream = getClass().getClassLoader().getResourceAsStream(resource);
                if (stream == null) {
                    throw new IllegalStateException("Firebase credentials not found on classpath: " + resource);
                }
            } else {
                stream = new FileInputStream(serviceAccountPath.trim());
            }
        }

        if (stream == null) {
            log.warn("Firebase service account not configured. Set FIREBASE_CREDENTIALS_JSON (env var) or firebase.service-account-path. Auth filter will reject all requests until Firebase is configured.");
            return;
        }

        try (InputStream s = stream) {
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(s))
                    .build();

            if (FirebaseApp.getApps().isEmpty()) {
                FirebaseApp.initializeApp(options);
                log.info("Firebase initialized successfully");
            }
        }
    }
}

