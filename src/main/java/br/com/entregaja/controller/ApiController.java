package br.com.entregaja.controller;

import br.com.entregaja.dto.OrderRequest;
import br.com.entregaja.model.Coupon;
import br.com.entregaja.model.CustomerOrder;
import br.com.entregaja.model.Promotion;
import br.com.entregaja.model.Product;
import br.com.entregaja.model.Store;
import br.com.entregaja.repository.CategoryRepository;
import br.com.entregaja.repository.CustomerOrderRepository;
import br.com.entregaja.repository.ProductRepository;
import br.com.entregaja.repository.PromotionRepository;
import br.com.entregaja.repository.StoreRepository;
import br.com.entregaja.service.CouponService;
import br.com.entregaja.service.OrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ApiController {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final CategoryRepository categories;
    private final StoreRepository stores;
    private final ProductRepository products;
    private final CustomerOrderRepository orders;
    private final PromotionRepository promotions;
    private final CouponService couponService;
    private final OrderService orderService;

    public ApiController(CategoryRepository categories, StoreRepository stores, ProductRepository products,
                         CustomerOrderRepository orders, PromotionRepository promotions,
                         CouponService couponService, OrderService orderService) {
        this.categories = categories;
        this.stores = stores;
        this.products = products;
        this.orders = orders;
        this.promotions = promotions;
        this.couponService = couponService;
        this.orderService = orderService;
    }

    public record CategoryView(Long id, String name, String emoji) {}

    public record StoreView(Long id, String name, String description, String imageUrl,
                            BigDecimal deliveryFee, Integer deliveryMinutes, Integer deliveryMaxMinutes,
                            Double rating, String offerLabel, Long categoryId, String categoryName) {}

    public record ProductView(Long id, String name, String description, BigDecimal price,
                              BigDecimal oldPrice, String imageUrl, Integer stock,
                              Long storeId, String storeName) {}

    public record ItemView(Long productId, Long storeId, String productName, String imageUrl,
                           Integer quantity, BigDecimal unitPrice, BigDecimal total) {}

    public record OrderView(Long id, String customerName, String customerEmail, String deliveryAddress,
                            BigDecimal subtotal, BigDecimal deliveryFee, BigDecimal discount, String couponCode,
                            BigDecimal total, String status, OffsetDateTime createdAt, List<ItemView> items) {}

    public record CouponView(Long id, String code, String title, String description, String offerLabel,
                             BigDecimal discountValue, BigDecimal minOrderValue,
                             String categoryScope, String releaseTime) {}

    public record PromotionView(Long id, String title, String subtitle, String badge, String tone) {}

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

    @PostMapping("/orders")
    public OrderView createOrder(@Valid @RequestBody OrderRequest request) {
        return view(orderService.create(request));
    }

    @GetMapping("/orders")
    public List<OrderView> orders(@RequestParam @Email String email) {
        return orders.findByCustomerEmailIgnoreCaseOrderByCreatedAtDesc(email).stream()
                .map(this::view).toList();
    }

    @GetMapping("/orders/{id}")
    public OrderView order(@PathVariable Long id) {
        return orders.findById(id).map(this::view)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado."));
    }

    private StoreView view(Store store) {
        return new StoreView(store.getId(), store.getName(), store.getDescription(), store.getImageUrl(),
                store.getDeliveryFee(), store.getDeliveryMinutes(), store.getDeliveryMaxMinutes(),
                store.getRating(), store.getOfferLabel(), store.getCategory().getId(),
                store.getCategory().getName());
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

    private OrderView view(CustomerOrder order) {
        List<ItemView> items = order.getItems().stream()
                .map(item -> new ItemView(
                        item.getProduct().getId(), item.getStore().getId(), item.getProduct().getName(),
                        item.getProduct().getImageUrl(), item.getQuantity(), item.getUnitPrice(),
                        item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()))))
                .toList();
        BigDecimal discount = order.getDiscount() == null ? BigDecimal.ZERO : order.getDiscount();
        return new OrderView(order.getId(), order.getCustomerName(), order.getCustomerEmail(),
                order.getDeliveryAddress(), order.getSubtotal(), order.getDeliveryFee(), discount,
                order.getCouponCode(), order.getTotal(), order.getStatus().name(), order.getCreatedAt(), items);
    }
}
