package br.com.entregaja.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

/**
 * Transacao de pagamento. NUNCA armazena numero de cartao, CVV ou token de cartao:
 * o provider guarda esses dados e aqui fica apenas a referencia da transacao.
 */
@Entity
@Table(name = "payments", uniqueConstraints = {
        @UniqueConstraint(columnNames = "order_id"),
        @UniqueConstraint(columnNames = "idempotency_key"),
        @UniqueConstraint(columnNames = "provider_payment_id")
})
@Getter
@Setter
@NoArgsConstructor
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;

    /** mercadopago | mock */
    @Column(nullable = false, length = 30)
    private String provider = "mock";

    @Column(nullable = false, length = 20)
    private String method = "PIX";

    @Column(name = "provider_payment_id", length = 120)
    private String providerPaymentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status = PaymentStatus.PENDING;

    @Column(nullable = false, precision = 10, scale = 2)
    private java.math.BigDecimal amount;

    /** Chave enviada ao provider para evitar cobranca duplicada em retries. */
    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    @Column(name = "pix_qr_code", length = 2000)
    private String pixQrCode;

    @Column(name = "pix_qr_code_base64", columnDefinition = "TEXT")
    private String pixQrCodeBase64;

    @Column(name = "pix_copy_paste", length = 2000)
    private String pixCopyPaste;

    @Column(name = "failure_reason", length = 300)
    private String failureReason;

    @Column(nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @Column(nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();

    @Column(name = "paid_at")
    private OffsetDateTime paidAt;

    public Payment(CustomerOrder order, java.math.BigDecimal amount, String idempotencyKey, String provider) {
        this.order = order;
        this.amount = amount;
        this.idempotencyKey = idempotencyKey;
        this.provider = provider;
    }
}
