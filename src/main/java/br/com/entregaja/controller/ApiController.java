package br.com.entregaja.controller;

import br.com.entregaja.dto.OrderRequest;
import br.com.entregaja.model.*;
import br.com.entregaja.repository.*;
import br.com.entregaja.service.*;
import br.com.entregaja.service.payment.WebhookSignatureVerifier;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final CategoryRepository categories;
    private final StoreRepository stores;
    private final ProductRepository products;
    private final CustomerOrderRepository orders;
    private final PromotionRepository promotions;
    private final CourierPositionRepository positions;
    private final CouponService couponService;
    private final OrderService orderService;
    private final PaymentService paymentService;
    private final AuthGuard auth;
    private final GeoService geo;
    private final WebhookSignatureVerifier signature;
    private final boolean allowMockApproval;

    public ApiController(CategoryRepository categories, StoreRepository stores, ProductRepository products,
                         CustomerOrderRepository orders, PromotionRepository promotions,
                         CourierPositionRepository positions, CouponService couponService,
                         OrderService orderService, PaymentService paymentService, AuthGuard auth,
                         GeoService geo, WebhookSignatureVerifier signature,
                         @Value("${app.payment.allow-mock-approval:false}") boolean allowMockApproval) {
        this.categories = categories;
        this.stores = stores;
        this.products = products;
        this.orders = orders;
        this.promotions = promotions;
        this.positions = positions;
        this.couponService = couponService;
        this.orderService = orderService;
        this.paymentService = paymentService;
        this.auth = auth;
        this.geo = geo;
        this.signature = signature;
        this.allowMockApproval = allowMockApproval;
    }

    public record CategoryView(Long id, String name, String emoji) {}

    public record StoreView(Long id, String name, String description, String imageUrl,
                            BigDecimal deliveryFee, Integer deliveryMinutes, Integer deliveryMaxMinutes,
                            Double rating, String offerLabel, Long categoryId, String categoryName,
                            String address, Double latitude, Double longitude) {}

    public record ProductView(Long id, String name, String description, BigDecimal price,
                              BigDecimal oldPrice, String imageUrl, Integer stock,
                              Long storeId, String storeName) {}

    public record ItemView(Long productId, Long storeId, String productName, String imageUrl,
                           Integer quantity, BigDecimal unitPrice, BigDecimal total) {}

    public record PaymentView(Long id, String provider, String method, String status, BigDecimal amount,
                              String providerPaymentId, String pixQrCode, String pixQrCodeBase64,
                              String pixCopyPaste, OffsetDateTime paidAt, String failureReason,
                              boolean mockApprovable) {}

    public record OrderView(Long id, String customerName, String customerEmail, String deliveryAddress,
                            Double deliveryLatitude, Double deliveryLongitude, Long customerId,
                            BigDecimal subtotal, BigDecimal deliveryFee, BigDecimal discount, String couponCode,
                            BigDecimal total, String status, OffsetDateTime createdAt,
                            List<ItemView> items, PaymentView payment) {}

    public record CheckoutView(OrderView order, String trackingToken, PaymentView payment) {}

    public record CouponView(Long id, String code, String title, String description, String offerLabel,
                             BigDecimal discountValue, BigDecimal minOrderValue,
                             String categoryScope, String releaseTime) {}

    public record PromotionView(Long id, String title, String subtitle, String badge, String tone) {}

    public record AddressView(String cep, String street, String neighborhood, String city, String state,
                              String formatted, Double latitude, Double longitude, boolean estimated) {}

    public record PositionView(Double latitude, Double longitude, OffsetDateTime recordedAt) {}

    public record TrackingView(Long orderId, String orderStatus, String deliveryStatus, Double progress,
                               OffsetDateTime etaAt, String courierName, String courierVehicle,
                               Double courierLatitude, Double courierLongitude,
                               Double storeLatitude, Double storeLongitude,
                               Double customerLatitude, Double customerLongitude,
                               Double distanceKm, List<PositionView> trail) {}

    @GetMapping("/health")
    public String health() {
        return "EntregaJá API online";
    }

    @GetMapping("/categories")
    public List<CategoryView> categories() {
        return categories.findAll().stream()
                .map(category -> new CategoryView(category.getId(), category.getName(), category.getEmoji()))
                .toList();
    }

    @GetMapping("/stores")
    public List<StoreView> stores(@RequestParam(required = false) Long categoryId) {
        List<Store> list = categoryId == null
                ? stores.findByActiveTrueOrderByRatingDesc()
                : stores.findByActiveTrueAndCategoryIdOrderByRatingDesc(categoryId);
        return list.stream().map(this::view).toList();
    }

    @GetMapping("/stores/{id}")
    public StoreView store(@PathVariable Long id) {
        return stores.findById(id).filter(Store::isActive).map(this::view)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Loja não encontrada."));
    }

    @GetMapping("/products")
    public List<ProductView> products(@RequestParam(required = false) Long storeId,
                                      @RequestParam(required = false) String search) {
        List<Product> list;
        if (storeId != null) {
            list = products.findByAvailableTrueAndStoreId(storeId);
        } else if (search != null && !search.isBlank()) {
            list = products.findByAvailableTrueAndNameContainingIgnoreCase(search);
        } else {
            list = products.findAll().stream().filter(Product::isAvailable).toList();
        }
        return list.stream().map(this::view).toList();
    }

    @GetMapping("/coupons")
    public List<CouponView> coupons() {
        return couponService.available().stream().map(this::view).toList();
    }

    @GetMapping("/promotions")
    public List<PromotionView> promotions() {
        return promotions.findByActiveTrueOrderBySortOrderAsc().stream()
                .map(p -> new PromotionView(p.getId(), p.getTitle(), p.getSubtitle(), p.getBadge(), p.getTone()))
                .toList();
    }

    @GetMapping("/address/cep/{cep}")
    public AddressView cep(@PathVariable String cep) {
        GeoService.AddressView view = geo.cep(cep);
        return new AddressView(view.cep(), view.street(), view.neighborhood(), view.city(), view.state(),
                view.formatted(), view.latitude(), view.longitude(), view.estimated());
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public CheckoutView createOrder(@Valid @RequestBody OrderRequest request) {
        CheckoutResult result = orderService.create(request);
        return new CheckoutView(view(result.order()), result.trackingToken(), view(result.payment()));
    }

    /** Historico: exige sessao e so devolve pedidos da propria conta. */
    @GetMapping("/orders")
    public List<OrderView> orders(@RequestParam @Email String email,
                                  @RequestHeader(value = "Authorization", required = false) String authorization) {
        auth.requireOwner(email, authorization);
        return orders.findByCustomerEmailIgnoreCaseOrderByCreatedAtDesc(email).stream()
                .map(this::view).toList();
    }

    @GetMapping("/orders/{id}")
    public OrderView order(@PathVariable Long id,
                           @RequestHeader(value = "Authorization", required = false) String authorization,
                           @RequestHeader(value = "X-Tracking-Token", required = false) String trackingToken) {
        return view(authorizedOrder(id, authorization, trackingToken));
    }

    @GetMapping("/orders/{id}/payment")
    public PaymentView payment(@PathVariable Long id,
                               @RequestHeader(value = "Authorization", required = false) String authorization,
                               @RequestHeader(value = "X-Tracking-Token", required = false) String trackingToken) {
        CustomerOrder order = authorizedOrder(id, authorization, trackingToken);
        return order.getPayment() == null ? null : view(order.getPayment());
    }

    @PostMapping("/orders/{id}/payment/refresh")
    public PaymentView refresh(@PathVariable Long id,
                               @RequestHeader(value = "Authorization", required = false) String authorization,
                               @RequestHeader(value = "X-Tracking-Token", required = false) String trackingToken) {
        authorizedOrder(id, authorization, trackingToken);
        return view(paymentService.refresh(id));
    }

    @PostMapping("/orders/{id}/payment/mock-approve")
    public PaymentView approveMock(@PathVariable Long id,
                                   @RequestHeader(value = "Authorization", required = false) String authorization,
                                   @RequestHeader(value = "X-Tracking-Token", required = false) String trackingToken) {
        authorizedOrder(id, authorization, trackingToken);
        return view(paymentService.approveMock(id));
    }

    @GetMapping("/orders/{id}/tracking")
    public TrackingView tracking(@PathVariable Long id,
                                 @RequestHeader(value = "Authorization", required = false) String authorization,
                                 @RequestHeader(value = "X-Tracking-Token", required = false) String trackingToken) {
        CustomerOrder order = authorizedOrder(id, authorization, trackingToken);
        Delivery delivery = order.getDelivery();
        if (delivery == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Aguardando confirmação do pagamento.");
        }
        Courier courier = delivery.getCourier();
        List<PositionView> trail = positions.findByDeliveryOrderByRecordedAtAsc(delivery).stream()
                .map(p -> new PositionView(p.getLatitude(), p.getLongitude(), p.getRecordedAt())).toList();
        if (trail.size() > 40) trail = trail.subList(trail.size() - 40, trail.size());

        return new TrackingView(order.getId(), order.getStatus().name(), delivery.getStatus().name(),
                delivery.getProgress(), delivery.getEtaAt(), courier.getName(), courier.getVehicle(),
                courier.getLatitude(), courier.getLongitude(), delivery.getStoreLatitude(),
                delivery.getStoreLongitude(), delivery.getCustomerLatitude(), delivery.getCustomerLongitude(),
                delivery.getDistanceKm(), trail);
    }

    /** Webhook do Mercado Pago: assinatura validada antes de consultar e confirmar a transacao. */
    @PostMapping("/payments/webhook/mercadopago")
    public Map<String, Boolean> webhook(
            @RequestHeader(value = "X-Signature", required = false) String signatureHeader,
            @RequestHeader(value = "X-Request-Id", required = false) String requestId,
            @RequestBody Map<String, Object> body
    ) {
        Object data = body.get("data");
        String paymentId = data instanceof Map<?, ?> map && map.get("id") != null
                ? String.valueOf(map.get("id")) : null;
        if (paymentId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Webhook sem id de pagamento.");
        }
        signature.verify(signatureHeader, requestId, paymentId);
        paymentService.confirmProviderPayment(paymentId);
        return Map.of("received", true);
    }

    private CustomerOrder authorizedOrder(Long id, String authorization, String trackingToken) {
        CustomerOrder order = orders.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado."));
        if (trackingToken != null && !trackingToken.isBlank()
                && order.getTrackingTokenHash() != null
                && TokenHasher.sha256(trackingToken).equals(order.getTrackingTokenHash())) {
            return order;
        }
        auth.requireOwner(order.getCustomerEmail(), authorization);
        return order;
    }

    private StoreView view(Store store) {
        return new StoreView(store.getId(), store.getName(), store.getDescription(), store.getImageUrl(),
                store.getDeliveryFee(), store.getDeliveryMinutes(), store.getDeliveryMaxMinutes(),
                store.getRating(), store.getOfferLabel(), store.getCategory().getId(),
                store.getCategory().getName(), store.getAddress(), store.getLatitude(), store.getLongitude());
    }

    private ProductView view(Product product) {
        return new ProductView(product.getId(), product.getName(), product.getDescription(), product.getPrice(),
                product.getOldPrice(), product.getImageUrl(), product.getStock(),
                product.getStore().getId(), product.getStore().getName());
    }

    private CouponView view(Coupon coupon) {
        String release = coupon.getReleaseTime() == null ? null : coupon.getReleaseTime().format(TIME);
        return new CouponView(coupon.getId(), coupon.getCode(), coupon.getTitle(), coupon.getDescription(),
                coupon.offerLabel(), coupon.getDiscountValue(), coupon.getMinOrderValue(),
                coupon.getCategoryScope(), release);
    }

    private PaymentView view(Payment payment) {
        if (payment == null) return null;
        return new PaymentView(payment.getId(), payment.getProvider(), payment.getMethod(),
                payment.getStatus().name(), payment.getAmount(), payment.getProviderPaymentId(),
                payment.getPixQrCode(), payment.getPixQrCodeBase64(), payment.getPixCopyPaste(),
                payment.getPaidAt(), payment.getFailureReason(),
                allowMockApproval && "mock".equals(payment.getProvider()));
    }

    private OrderView view(CustomerOrder order) {
        List<ItemView> items = order.getItems().stream()
                .map(item -> new ItemView(
                        item.getProduct().getId(), item.getStore().getId(), item.getProduct().getName(),
                        item.getProduct().getImageUrl(), item.getQuantity(), item.getUnitPrice(),
                        item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()))))
                .toList();
        BigDecimal discount = order.getDiscount() == null ? BigDecimal.ZERO : order.getDiscount();
        return new OrderView(order.getId(), order.getCustomerName(), order.getCustomerEmail(),
                order.getDeliveryAddress(), order.getDeliveryLatitude(), order.getDeliveryLongitude(),
                order.getCustomer() == null ? null : order.getCustomer().getId(),
                order.getSubtotal(), order.getDeliveryFee(), discount,
                order.getCouponCode(), order.getTotal(), order.getStatus().name(), order.getCreatedAt(),
                items, view(order.getPayment()));
    }
}
