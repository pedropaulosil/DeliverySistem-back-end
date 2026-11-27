package br.com.entregaja.service;

import br.com.entregaja.model.CustomerOrder;
import br.com.entregaja.model.OrderStatus;
import br.com.entregaja.model.Payment;
import br.com.entregaja.model.PaymentStatus;
import br.com.entregaja.repository.CustomerOrderRepository;
import br.com.entregaja.repository.PaymentRepository;
import br.com.entregaja.service.payment.MockPaymentGateway;
import br.com.entregaja.service.payment.PaymentGateway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;

/** Orquestra a transacao: cria cobranca, consulta status e confirma o pedido so na aprovacao. */
@Service
public class PaymentService {
    private final PaymentRepository payments;
    private final CustomerOrderRepository orders;
    private final PaymentGateway gateway;
    private final TrackingService tracking;
    private final GeoService geo;
    private final boolean allowMockApproval;

    public PaymentService(PaymentRepository payments, CustomerOrderRepository orders, PaymentGateway gateway,
                          TrackingService tracking, GeoService geo,
                          @Value("${app.payment.allow-mock-approval:false}") boolean allowMockApproval) {
        this.payments = payments;
        this.orders = orders;
        this.gateway = gateway;
        this.tracking = tracking;
        this.geo = geo;
        this.allowMockApproval = allowMockApproval;
    }

    /** Chama o provider uma unica vez por pedido, mesmo se o cliente repetir o request. */
    @Transactional
    public Payment create(CustomerOrder order, String requestId) {
        String key = requestId == null || requestId.isBlank()
                ? "ej-" + order.getId() + "-" + order.getCreatedAt().toEpochSecond()
                : "ej-" + requestId;
        Payment existing = payments.findByIdempotencyKey(key).orElse(null);
        if (existing != null) return existing;

        PaymentGateway.GatewayCharge charge = gateway.charge(new PaymentGateway.GatewayChargeRequest(
                "order-" + order.getId(),
                order.getTotal(),
                "Pedido #" + order.getId() + " - EntregaJa",
                order.getCustomerEmail(),
                key,
                null
        ));

        Payment payment = new Payment(order, order.getTotal(), key, gateway.provider());
        payment.setProviderPaymentId(charge.paymentId());
        payment.setPixQrCode(charge.pixQrCode());
        payment.setPixQrCodeBase64(charge.pixQrCodeBase64());
        payment.setPixCopyPaste(charge.pixCopyPaste());
        payment.setStatus(charge.status());
        payments.save(payment);

        if (charge.status() == PaymentStatus.PAID) {
            apply(payment, charge.status(), charge.rawStatus());
        }
        return payment;
    }

    /** Consulta o provider e atualiza o estado local. Usado pelo polling do frontend. */
    @Transactional
    public Payment refresh(Long orderId) {
        Payment payment = payments.findByOrder(orderReference(orderId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pagamento não encontrado."));
        if (payment.getStatus() == PaymentStatus.PAID || payment.getStatus() == PaymentStatus.CANCELLED) {
            return payment;
        }
        PaymentGateway.GatewayPaymentStatus remote = gateway.fetch(payment.getProviderPaymentId());
        apply(payment, remote.status(), remote.failureReason());
        return payment;
    }

    /** Confirmacao vinda do webhook: so aceita se o id pertencer a um pedido local. */
    @Transactional
    public Payment confirmProviderPayment(String providerPaymentId) {
        Payment payment = payments.findByProviderPaymentId(providerPaymentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transação não encontrada."));
        PaymentGateway.GatewayPaymentStatus remote = gateway.fetch(providerPaymentId);
        apply(payment, remote.status(), remote.failureReason());
        return payment;
    }

    /** Aprovacao manual exclusiva do gateway mock, habilitada apenas no perfil dev. */
    @Transactional
    public Payment approveMock(Long orderId) {
        if (!allowMockApproval || !(gateway instanceof MockPaymentGateway mock)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Aprovação manual disponível apenas em desenvolvimento.");
        }
        Payment payment = payments.findByOrder(orderReference(orderId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pagamento não encontrado."));
        if (!mock.approve(payment.getProviderPaymentId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Transação de teste não encontrada.");
        }
        apply(payment, PaymentStatus.PAID, "approved");
        return payment;
    }

    private CustomerOrder orderReference(Long id) {
        return orders.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado."));
    }

    private void apply(Payment payment, PaymentStatus status, String detail) {
        if (payment.getStatus() == status && status != PaymentStatus.PAID) return;

        payment.setStatus(status);
        payment.setUpdatedAt(OffsetDateTime.now());
        if (status == PaymentStatus.PAID && payment.getPaidAt() == null) {
            payment.setPaidAt(OffsetDateTime.now());
            CustomerOrder order = payment.getOrder();
            order.setStatus(OrderStatus.CONFIRMED);
            order.setUpdatedAt(OffsetDateTime.now());
            GeoService.GeoPoint customer = geo.resolve(order.getDeliveryAddress(),
                    order.getDeliveryLatitude(), order.getDeliveryLongitude());
            tracking.start(order, customer);
        } else if (status == PaymentStatus.FAILED || status == PaymentStatus.CANCELLED) {
            payment.setFailureReason(detail);
            CustomerOrder order = payment.getOrder();
            order.setStatus(status == PaymentStatus.FAILED ? OrderStatus.PAYMENT_FAILED : OrderStatus.CANCELLED);
            order.setUpdatedAt(OffsetDateTime.now());
        }
        payments.save(payment);
    }
}
