package br.com.entregaja.controller;

import br.com.entregaja.dto.OrderRequest;
import br.com.entregaja.model.*;
import br.com.entregaja.repository.*;
import br.com.entregaja.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@RestController @RequestMapping("/api")
public class ApiController {
 private final CategoryRepository categories; private final StoreRepository stores; private final ProductRepository products;
 private final CustomerOrderRepository orders; private final OrderService orderService;
 public ApiController(CategoryRepository c,StoreRepository s,ProductRepository p,CustomerOrderRepository o,OrderService os){categories=c;stores=s;products=p;orders=o;orderService=os;}
 public record CategoryView(Long id,String name,String emoji){}
 public record StoreView(Long id,String name,String description,String imageUrl,BigDecimal deliveryFee,Integer deliveryMinutes,Double rating,Long categoryId,String categoryName){}
 public record ProductView(Long id,String name,String description,BigDecimal price,String imageUrl,Integer stock,Long storeId,String storeName){}
 public record ItemView(Long productId,String productName,String imageUrl,Integer quantity,BigDecimal unitPrice,BigDecimal total){}
 public record OrderView(Long id,String customerName,String customerEmail,String deliveryAddress,BigDecimal subtotal,BigDecimal deliveryFee,BigDecimal total,String status,OffsetDateTime createdAt,List<ItemView> items){}
 @GetMapping("/health") public String health(){return "EntregaJá API online";}
 @GetMapping("/categories") public List<CategoryView> categories(){return categories.findAll().stream().map(c->new CategoryView(c.getId(),c.getName(),c.getEmoji())).toList();}
 @GetMapping("/stores") public List<StoreView> stores(@RequestParam(required=false) Long categoryId){List<Store> list=categoryId==null?stores.findByActiveTrueOrderByRatingDesc():stores.findByActiveTrueAndCategoryIdOrderByRatingDesc(categoryId);return list.stream().map(this::view).toList();}
 @GetMapping("/stores/{id}") public StoreView store(@PathVariable Long id){return stores.findById(id).filter(Store::isActive).map(this::view).orElseThrow(()->new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND,"Loja não encontrada"));}
 @GetMapping("/products") public List<ProductView> products(@RequestParam(required=false) Long storeId,@RequestParam(required=false) String search){List<Product> list=storeId!=null?products.findByAvailableTrueAndStoreId(storeId):search!=null&&!search.isBlank()?products.findByAvailableTrueAndNameContainingIgnoreCase(search):products.findAll().stream().filter(Product::isAvailable).toList();return list.stream().map(this::view).toList();}
 @PostMapping("/orders") public OrderView createOrder(@Valid @RequestBody OrderRequest request){return view(orderService.create(request));}
 @GetMapping("/orders") public List<OrderView> orders(@RequestParam @jakarta.validation.constraints.Email String email){return orders.findByCustomerEmailIgnoreCaseOrderByCreatedAtDesc(email).stream().map(this::view).toList();}
 @GetMapping("/orders/{id}") public OrderView order(@PathVariable Long id){return orders.findById(id).map(this::view).orElseThrow(()->new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND,"Pedido não encontrado"));}
 private StoreView view(Store s){return new StoreView(s.getId(),s.getName(),s.getDescription(),s.getImageUrl(),s.getDeliveryFee(),s.getDeliveryMinutes(),s.getRating(),s.getCategory().getId(),s.getCategory().getName());}
 private ProductView view(Product p){return new ProductView(p.getId(),p.getName(),p.getDescription(),p.getPrice(),p.getImageUrl(),p.getStock(),p.getStore().getId(),p.getStore().getName());}
 private OrderView view(CustomerOrder o){return new OrderView(o.getId(),o.getCustomerName(),o.getCustomerEmail(),o.getDeliveryAddress(),o.getSubtotal(),o.getDeliveryFee(),o.getTotal(),o.getStatus().name(),o.getCreatedAt(),o.getItems().stream().map(i->new ItemView(i.getProduct().getId(),i.getProduct().getName(),i.getProduct().getImageUrl(),i.getQuantity(),i.getUnitPrice(),i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())))).toList());}
}
