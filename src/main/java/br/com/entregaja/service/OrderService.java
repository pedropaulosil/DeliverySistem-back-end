package br.com.entregaja.service;

import br.com.entregaja.dto.OrderRequest;
import br.com.entregaja.model.*;
import br.com.entregaja.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.*;

@Service
public class OrderService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder URL = Base64.getUrlEncoder().withoutPadding();

    private final ProductRepository products;
    private final CustomerOrderRepository orders;
    private final CustomerRepository customers;
    private final CouponService coupons;
    private final PaymentService payments;
    private final GeoService geo;

    public OrderService(ProductRepository products, CustomerOrderRepository orders,
                        CustomerRepository customers, CouponService coupons,
                        PaymentService payments, GeoService geo) {
        this.products = products;
        this.orders = orders;
        this.customers = customers;
        this.coupons = coupons;
        this.payments = payments;
        this.geo = geo;
    }

    @Transactional
    public CheckoutResult create(OrderRequest request) {
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        request.items().forEach(item -> quantities.merge(item.productId(), item.quantity(), Integer::sum));

        List<Product> selected = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            Product product = products.findById(entry.getKey())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Produto não encontrado: " + entry.getKey()));
            if (!product.isAvailable() || product.getStock() < entry.getValue()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Produto sem estoque suficiente: " + product.getName());
            }
            selected.add(product);
        }

        Set<Long> storeIds = new HashSet<>();
        selected.forEach(product -> storeIds.add(product.getStore().getId()));
        if (storeIds.size() != 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Um pedido deve conter produtos de uma única loja.");
        }

        Store store = selected.get(0).getStore();
        BigDecimal subtotal = BigDecimal.ZERO;
        CustomerOrder order = new CustomerOrder();
        order.setCustomerName(request.customerName());
        order.setCustomerEmail(request.customerEmail());
        order.setDeliveryAddress(request.deliveryAddress());
        order.setStatus(OrderStatus.AWAITING_PAYMENT);

        GeoService.GeoPoint point = geo.resolve(request.deliveryAddress(),
                request.deliveryLatitude(), request.deliveryLongitude());
        order.setDeliveryLatitude(point.latitude());
        order.setDeliveryLongitude(point.longitude());
        order.setCustomer(resolveCustomer(request, point));

        for (Product product : selected) {
            int quantity = quantities.get(product.getId());
            subtotal = subtotal.add(product.getPrice().multiply(BigDecimal.valueOf(quantity)));
            product.setStock(product.getStock() - quantity);
            if (product.getStock() == 0) product.setAvailable(false);
            order.addItem(new OrderItem(product, store, quantity, product.getPrice()));
        }

        String couponCode = request.couponCode() == null || request.couponCode().isBlank()
                ? null : request.couponCode().trim().toUpperCase();
        BigDecimal discount = coupons.discountFor(couponCode, subtotal, store.getCategory().getName());
        BigDecimal fee = store.getDeliveryFee();

        order.setCouponCode(couponCode);
        order.setDiscount(discount);
        order.setSubtotal(subtotal);
        order.setDeliveryFee(fee);
        order.setTotal(subtotal.add(fee).subtract(discount));

        byte[] tokenBytes = new byte[32];
        RANDOM.nextBytes(tokenBytes);
        String trackingToken = URL.encodeToString(tokenBytes);
        order.setTrackingTokenHash(TokenHasher.sha256(trackingToken));

        orders.save(order);
        Payment payment = payments.create(order, request.requestId());
        return new CheckoutResult(order, trackingToken, payment);
    }

    private Customer resolveCustomer(OrderRequest request, GeoService.GeoPoint point) {
        if (request.customerId() != null) {
            return customers.findById(request.customerId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não encontrado."));
        }
        String email = request.customerEmail().trim().toLowerCase(Locale.ROOT);
        return customers.findByEmailIgnoreCase(email).orElseGet(() -> customers.save(new Customer(
                request.customerName().trim(), email, null, request.deliveryAddress(),
                point.latitude(), point.longitude())));
    }

}
