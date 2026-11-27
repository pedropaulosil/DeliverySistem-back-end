package br.com.entregaja.service.payment;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;

/** Valida a assinatura x-signature do Mercado Pago antes de confiar no webhook. */
@Component
public class WebhookSignatureVerifier {
    private final String secret;

    public WebhookSignatureVerifier(@Value("${app.payment.mercadopago.webhook-secret:}") String secret) {
        this.secret = secret;
    }

    public void verify(String signature, String requestId, String dataId) {
        if (secret == null || secret.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Webhook não configurado.");
        }
        if (signature == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Assinatura ausente.");
        }

        String ts = part(signature, "ts");
        String v1 = part(signature, "v1");
        if (ts == null || v1 == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Assinatura inválida.");
        }

        long timestamp;
        try {
            timestamp = Long.parseLong(ts);
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Assinatura inválida.");
        }
        if (Math.abs(Instant.now().getEpochSecond() - timestamp) > 300) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Webhook expirado.");
        }

        String manifest = "id:" + dataId + ";request-id:" + (requestId == null ? "" : requestId)
                + ";ts:" + ts + ";";
        byte[] expected;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            expected = mac.doFinal(manifest.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Falha ao validar webhook.");
        }

        byte[] received;
        try {
            received = hexToBytes(v1);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Assinatura inválida.");
        }
        if (!MessageDigest.isEqual(expected, received)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Assinatura inválida.");
        }
    }

    private String part(String header, String key) {
        for (String item : header.split(",")) {
            String[] pair = item.trim().split("=", 2);
            if (pair.length == 2 && key.equals(pair[0].trim())) return pair[1].trim();
        }
        return null;
    }

    private byte[] hexToBytes(String hex) {
        if (hex.length() % 2 != 0) throw new IllegalArgumentException("hex ímpar");
        byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < out.length; i++) {
            int value = Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
            out[i] = (byte) value;
        }
        return out;
    }
}
