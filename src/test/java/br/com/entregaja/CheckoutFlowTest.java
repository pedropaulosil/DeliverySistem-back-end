package br.com.entregaja;

import br.com.entregaja.service.TrackingService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:entregaja_test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.tracking.tick-ms=60000",
        "app.payment.mercadopago.webhook-secret=test-secret"
})
class CheckoutFlowTest {
    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    @Autowired
    ObjectMapper mapper;

    @Autowired
    TrackingService trackingService;

    private String url(String path) {
        return "http://localhost:" + port + "/api" + path;
    }

    private ResponseEntity<String> call(HttpMethod method, String path, Object body, HttpHeaders headers) {
        HttpHeaders h = headers == null ? new HttpHeaders() : headers;
        h.setContentType(MediaType.APPLICATION_JSON);
        return rest.exchange(url(path), method, new HttpEntity<>(body == null ? "" : body, h), String.class);
    }

    private JsonNode json(ResponseEntity<String> response) throws Exception {
        return mapper.readTree(response.getBody());
    }

    private HttpHeaders bearer(String token) {
        HttpHeaders h = new HttpHeaders();
        h.set("Authorization", "Bearer " + token);
        return h;
    }

    private HttpHeaders tracking(String token) {
        HttpHeaders h = new HttpHeaders();
        h.set("X-Tracking-Token", token);
        return h;
    }

    private String register(String name, String email) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("email", email);
        body.put("password", "Senha@123");
        ResponseEntity<String> response = call(HttpMethod.POST, "/auth/register", body, null);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return json(response).get("token").asText();
    }

    @Test
    void checkoutPixApprovalTrackingAndAuthorization() throws Exception {
        // Catálogo semeado fornece um produto real da primeira loja.
        ResponseEntity<String> products = call(HttpMethod.GET, "/products?storeId=1", null, null);
        assertThat(products.getStatusCode()).isEqualTo(HttpStatus.OK);
        long productId = json(products).get(0).get("id").asLong();

        Map<String, Object> item = new LinkedHashMap<>();
        item.put("productId", productId);
        item.put("quantity", 2);
        Map<String, Object> orderRequest = new LinkedHashMap<>();
        orderRequest.put("customerName", "Cliente Teste");
        orderRequest.put("customerEmail", "cliente.teste@exemplo.com");
        orderRequest.put("deliveryAddress", "Rua Augusta, 500 - Consolação, São Paulo/SP");
        orderRequest.put("deliveryLatitude", -23.5520);
        orderRequest.put("deliveryLongitude", -46.6610);
        orderRequest.put("requestId", "teste-pix-1");
        orderRequest.put("items", new Object[]{item});

        ResponseEntity<String> created = call(HttpMethod.POST, "/orders", orderRequest, null);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        JsonNode checkout = json(created);
        long orderId = checkout.get("order").get("id").asLong();
        String token = checkout.get("trackingToken").asText();

        assertThat(checkout.get("order").get("status").asText()).isEqualTo("AWAITING_PAYMENT");
        assertThat(checkout.get("payment").get("status").asText()).isEqualTo("PENDING");
        assertThat(checkout.get("payment").get("provider").asText()).isEqualTo("mock");
        assertThat(checkout.get("payment").get("pixQrCode").asText()).isNotBlank();
        assertThat(checkout.get("payment").get("pixCopyPaste").asText()).contains("BR.GOV.BCB.PIX");
        assertThat(token).isNotBlank();

        // Visitante consegue acompanhar apenas com o token de rastreio.
        assertThat(call(HttpMethod.GET, "/orders/" + orderId, null, tracking(token)).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.GET, "/orders/" + orderId, null, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);

        String ownerToken = register("Cliente Teste", "cliente.teste@exemplo.com");
        String otherToken = register("Outra Pessoa", "outra.pessoa@exemplo.com");

        ResponseEntity<String> history = call(HttpMethod.GET, "/orders?email=cliente.teste@exemplo.com",
                null, bearer(ownerToken));
        assertThat(history.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(json(history).size()).isEqualTo(1);

        assertThat(call(HttpMethod.GET, "/orders/" + orderId, null, bearer(otherToken)).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.GET, "/orders?email=cliente.teste@exemplo.com", null, bearer(otherToken))
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // Aprovação do pagamento inicia a entrega.
        ResponseEntity<String> approved = call(HttpMethod.POST, "/orders/" + orderId + "/payment/mock-approve",
                Map.of(), tracking(token));
        assertThat(approved.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(json(approved).get("status").asText()).isEqualTo("PAID");

        ResponseEntity<String> refreshed = call(HttpMethod.POST, "/orders/" + orderId + "/payment/refresh",
                Map.of(), bearer(ownerToken));
        assertThat(json(refreshed).get("status").asText()).isEqualTo("PAID");

        ResponseEntity<String> trackingResponse = call(HttpMethod.GET, "/orders/" + orderId + "/tracking",
                null, tracking(token));
        assertThat(trackingResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode trackingView = json(trackingResponse);
        assertThat(trackingView.get("courierName").asText()).isNotBlank();
        assertThat(trackingView.get("etaAt").isNull()).isFalse();
        assertThat(trackingView.get("storeLatitude").isDouble()).isTrue();
        assertThat(trackingView.get("customerLatitude").isDouble()).isTrue();
        assertThat(trackingView.get("trail").size()).isGreaterThanOrEqualTo(1);

        Thread.sleep(50);
        trackingService.advance();
        JsonNode moved = json(call(HttpMethod.GET, "/orders/" + orderId + "/tracking", null, tracking(token)));
        assertThat(moved.get("trail").size()).isGreaterThan(trackingView.get("trail").size());
        assertThat(moved.get("progress").asDouble()).isGreaterThan(0);

        // Webhook: assinatura inválida é recusada; assinatura válida confirma sem duplicar.
        String providerPaymentId = checkout.get("payment").get("providerPaymentId").asText();
        ResponseEntity<String> badWebhook = webhook(providerPaymentId, "bad-signature", "req-1");
        assertThat(badWebhook.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        ResponseEntity<String> goodWebhook = webhook(providerPaymentId, signature(providerPaymentId, "req-2"), "req-2");
        assertThat(goodWebhook.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(json(goodWebhook).get("received").asBoolean()).isTrue();
    }

    @Test
    void cepValidaDigits() {
        ResponseEntity<String> response = call(HttpMethod.GET, "/address/cep/123", null, null);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private ResponseEntity<String> webhook(String paymentId, String signature, String requestId) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Signature", signature);
        headers.set("X-Request-Id", requestId);
        Map<String, Object> body = Map.of("data", Map.of("id", paymentId));
        return rest.exchange(url("/payments/webhook/mercadopago"), HttpMethod.POST,
                new HttpEntity<>(body, headers), String.class);
    }

    private String signature(String paymentId, String requestId) throws Exception {
        long ts = Instant.now().getEpochSecond();
        String manifest = "id:" + paymentId + ";request-id:" + requestId + ";ts:" + ts + ";";
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("test-secret".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] hash = mac.doFinal(manifest.getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder();
        for (byte b : hash) hex.append(String.format("%02x", b));
        return "ts=" + ts + ",v1=" + hex;
    }
}
