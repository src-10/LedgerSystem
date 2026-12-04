package com.leonxranger.ledger.Services;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.ObjectReader;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;


public class SHA_Utility {
    private static final ObjectMapper objectMapper = new ObjectMapper();

    public static String generateHash(Object object) {
        try {
            String json = objectMapper.writeValueAsString(object);

            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            //hash functions operate on bytes not string
            byte[] encodedHash = digest.digest(json.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(encodedHash);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate SHA-256 hash", e);
        }

    }
}
