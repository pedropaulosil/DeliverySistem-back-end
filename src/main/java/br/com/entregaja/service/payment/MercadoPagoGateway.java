package br.com.entregaja.service.payment;

import br.com.entregaja.model.PaymentStatus;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;

/** Adapter real da API do Mercado Pago (PIX). So e criado quando provider=mercadopago. */
@Component
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "mercadopago")
public class MercadoPagoGateway implements PaymentGateway {
    private final RestClient client;
    private final ObjectMapper mapper;
    private final String accessToken;
    private final String notificationUrl;

    public MercadoPagoGateway(
            ObjectMapper mapper,
            @Value("${app.payment.mercadopago.access-token:}") String accessToken,
            @Value("${app.payment.mercadopago.notification-url:}") String notificationUrl,
            @Value("${app.payment.mercadopago.base-url:https://api.mercadopago.com}") String baseUrl
    ) {
        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalStateException(
                    "app.payment.provider=mercadopago exige app.payment.mercadopago.access-token (MERCADOPAGO_ACCESS_TOKEN).");
        }
        this.mapper = mapper;
        this.accessToken = accessToken;
        this.notificationUrl = notificationUrl;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(10000);
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    @Override
    public String provider() {
        return "mercadopago";
    }

    @Override
    public GatewayCharge charge(GatewayChargeRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("transaction_amount", request.amount());
        body.put("description", request.description());
        body.put("payment_method_id", "pix");
        body.put("external_reference", request.orderReference());
        body.put("payer", Map.of("email", request.payerEmail()));
        if (notificationUrl != null && !notificationUrl.isBlank()) {
            body.put("notification_url", notificationUrl);
        }

        try {
            String json = mapper.writeValueAsString(body);
            String response = client.post()
                    .uri("/v1/payments")
                    .header("Authorization", "Bearer " + accessToken)
                    .header("X-Idempotency-Key", request.idempotencyKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(json)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        throw new ResponseStatusException(
                                org.springframework.http.HttpStatus.BAD_GATEWAY,
                                "Mercado Pago recusou o pagamento (HTTP " + res.getStatusCode().value() + ").");
                    })
                    .body(String.class);
            JsonNode node = mapper.readTree(response);
            JsonNode interaction = node.path("point_of_interaction").path("transaction_data");
            return new GatewayCharge(
                    node.path("id").asText(),
                    statusOf(node.path("status").asText()),
                    text(interaction, "qr_code"),
                    text(interaction, "qr_code_base64"),
                    text(interaction, "qr_code"),
                    node.path("status").asText("pending")
            );
        } catch (ResponseStatusException e) {
            throw e;
        } catch (RestClientResponseException e) {
            throw new ResponseStatusException(org.springframework.http.HttpStatus.BAD_GATEWAY,
                    "Não foi possível criar a transação no Mercado Pago.");
        } catch (Exception e) {
            throw new ResponseStatusException(org.springframework.http.HttpStatus.BAD_GATEWAY,
                    "Não foi possível comunicar com o Mercado Pago.");
        }
    }

    @Override
    public GatewayPaymentStatus fetch(String providerPaymentId) {
        try {
            String response = client.get()
                    .uri("/v1/payments/{id}", providerPaymentId)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        throw new ResponseStatusException(org.springframework.http.HttpStatus.BAD_GATEWAY,
                                "Não foi possível consultar a transação (HTTP " + res.getStatusCode().value() + ").");
                    })
                    .body(String.class);
            JsonNode node = mapper.readTree(response);
            return new GatewayPaymentStatus(
                    statusOf(node.path("status").asText()),
                    node.path("status").asText("unknown"),
                    text(node, "status_detail")
            );
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(org.springframework.http.HttpStatus.BAD_GATEWAY,
                    "Não foi possível consultar o Mercado Pago.");
        }
    }

    private PaymentStatus statusOf(String raw) {
        if (raw == null) return PaymentStatus.PENDING;
        return switch (raw.toLowerCase()) {
            case "approved" -> PaymentStatus.PAID;
            case "rejected" -> PaymentStatus.FAILED;
            case "cancelled", "canceled", "refunded" -> PaymentStatus.CANCELLED;
            default -> PaymentStatus.PENDING;
        };
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }
}
