package br.com.entregaja.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

/** Emite e valida tokens de sessão assinados (HMAC-SHA256), sem dependência de JWT. */
@Service
public class AuthTokenService {
    private static final String HMAC = "HmacSHA256";
    private static final long DAYS_VALID = 7;
    private final byte[] secret;

    public AuthTokenService(@Value("${app.auth.secret}") String secret) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    public String issue(String email) {
        long expiresAt = Instant.now().plus(DAYS_VALID, ChronoUnit.DAYS).getEpochSecond();
        String payload = encode(email) + "." + expiresAt;
        return payload + "." + sign(payload);
    }

    /** @return o e-mail quando o token é válido; caso contrário, {@code null}. */
    public String emailFrom(String token) {
        if (token == null || token.isBlank()) return null;
        String[] parts = token.split("\\.");
        if (parts.length != 3) return null;

        String payload = parts[0] + "." + parts[1];
        byte[] expected = sign(payload).getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expected, parts[2].getBytes(StandardCharsets.UTF_8))) return null;

        try {
            if (Instant.now().getEpochSecond() > Long.parseLong(parts[1])) return null;
            return new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private String sign(String payload) {
        try {
            Mac mac = Mac.getInstance(HMAC);
            mac.init(new SecretKeySpec(secret, HMAC));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Não foi possível assinar a sessão.", e);
        }
    }

    private String encode(String value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
}
