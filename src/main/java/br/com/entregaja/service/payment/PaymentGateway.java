package br.com.entregaja.service.payment;

import br.com.entregaja.model.PaymentStatus;

import java.math.BigDecimal;

/**
 * Contrato isolado do provider. O dominio nao conhece Mercado Pago, Stripe etc.
 * Trocar de gateway = trocar a implementacao deste bean.
 */
public interface PaymentGateway {
    String provider();

    GatewayCharge charge(GatewayChargeRequest request);

    GatewayPaymentStatus fetch(String providerPaymentId);

    record GatewayChargeRequest(
            String orderReference,
            BigDecimal amount,
            String description,
            String payerEmail,
            String idempotencyKey,
            String notificationUrl
    ) {}

    record GatewayCharge(
            String paymentId,
            PaymentStatus status,
            String pixQrCode,
            String pixQrCodeBase64,
            String pixCopyPaste,
            String rawStatus
    ) {}

    record GatewayPaymentStatus(PaymentStatus status, String rawStatus, String failureReason) {}
}
