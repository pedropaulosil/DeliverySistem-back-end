package br.com.entregaja.service.payment;

import br.com.entregaja.model.PaymentStatus;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Gateway local para desenvolvimento: gera um QR valido visualmente e permite aprovacao manual. */
@Component
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "mock", matchIfMissing = true)
public class MockPaymentGateway implements PaymentGateway {
    private final Map<String, PaymentStatus> statuses = new ConcurrentHashMap<>();

    @Override
    public String provider() {
        return "mock";
    }

    @Override
    public GatewayCharge charge(GatewayChargeRequest request) {
        String id = "mock-" + UUID.randomUUID().toString().replace("-", "");
        statuses.put(id, PaymentStatus.PENDING);
        String payload = "00020126580014BR.GOV.BCB.PIX0136entregaja-" + id
                + "52040000530398654" + String.format("%.2f", request.amount()).replace('.', ',')
                + "5802BR5913ENTREGAJA6009SAO PAULO62070503***6304ABCD";
        return new GatewayCharge(id, PaymentStatus.PENDING, payload, fakeQr(payload), payload, "pending");
    }

    @Override
    public GatewayPaymentStatus fetch(String providerPaymentId) {
        PaymentStatus status = statuses.getOrDefault(providerPaymentId, PaymentStatus.PENDING);
        return new GatewayPaymentStatus(status, status.name().toLowerCase(), null);
    }

    /** Aprova uma transacao de teste. Nao existe em producao (provider != mock). */
    public boolean approve(String providerPaymentId) {
        if (!statuses.containsKey(providerPaymentId)) {
            return false;
        }
        statuses.put(providerPaymentId, PaymentStatus.PAID);
        return true;
    }

    private String fakeQr(String payload) {
        int modules = 29;
        int scale = 5;
        int size = modules * scale;
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, size, size);
        g.setColor(Color.BLACK);
        int seed = Math.abs(payload.hashCode());
        for (int y = 0; y < modules; y++) {
            for (int x = 0; x < modules; x++) {
                if ((x * 7 + y * 11 + seed + x * y) % 5 < 2) {
                    g.fillRect(x * scale, y * scale, scale, scale);
                }
            }
        }
        // Marcadores de canto para parecer um QR real no mini checkout.
        marker(g, 0, 0, scale);
        marker(g, (modules - 7) * scale, 0, scale);
        marker(g, 0, (modules - 7) * scale, scale);
        g.dispose();
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", output);
            return Base64.getEncoder().encodeToString(output.toByteArray());
        } catch (Exception e) {
            return Base64.getEncoder().encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        }
    }

    private void marker(Graphics2D g, int x, int y, int scale) {
        int size = 7 * scale;
        g.setColor(Color.BLACK);
        g.fillRect(x, y, size, size);
        g.setColor(Color.WHITE);
        g.fillRect(x + scale, y + scale, size - 2 * scale, size - 2 * scale);
        g.setColor(Color.BLACK);
        g.fillRect(x + 2 * scale, y + 2 * scale, size - 4 * scale, size - 4 * scale);
    }
}
