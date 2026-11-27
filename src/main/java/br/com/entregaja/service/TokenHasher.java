package br.com.entregaja.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public final class TokenHasher {
    private TokenHasher() {}

    public static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao processar token.", e);
        }
    }
}
