package br.com.entregaja.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity @Table(name="order_items")
@Getter @Setter @NoArgsConstructor
public class OrderItem {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional=false) private Product product;
    @ManyToOne(optional=false) private Store store;
    @ManyToOne(optional=false) private CustomerOrder order;
    @Column(nullable=false) private Integer quantity;
    @Column(nullable=false, precision=10,scale=2) private BigDecimal unitPrice;
    public OrderItem(Product product,Store store,Integer quantity,BigDecimal unitPrice){this.product=product;this.store=store;this.quantity=quantity;this.unitPrice=unitPrice;}
}
