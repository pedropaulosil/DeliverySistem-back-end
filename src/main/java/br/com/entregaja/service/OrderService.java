package br.com.entregaja.service;

import br.com.entregaja.dto.OrderRequest;
import br.com.entregaja.model.CustomerOrder;
import br.com.entregaja.model.OrderItem;
import br.com.entregaja.model.Product;
import br.com.entregaja.model.Store;
import br.com.entregaja.repository.CustomerOrderRepository;
import br.com.entregaja.repository.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class OrderService {
    private final ProductRepository products;
    private final CustomerOrderRepository orders;
    private final CouponService coupons;

    public OrderService(ProductRepository products, CustomerOrderRepository orders, CouponService coupons) {
        this.products = products;
        this.orders = orders;
        this.coupons = coupons;
    }

    @Transactional
    public CustomerOrder create(OrderRequest request) {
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

        for (Product product : selected) {
            int quantity = quantities.get(product.getId());
            subtotal = subtotal.add(product.getPrice().multiply(BigDecimal.valueOf(quantity)));
            product.setStock(product.getStock() - quantity);
            if (product.getStock() == 0) {
                product.setAvailable(false);
            }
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
        return orders.save(order);
    }
}
