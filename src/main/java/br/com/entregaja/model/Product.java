package br.com.entregaja.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name = "products")
@Getter
@Setter
@NoArgsConstructor
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    /** Preço anterior, quando o item está em promoção. */
    @Column(precision = 10, scale = 2)
    private BigDecimal oldPrice;

    @Column(nullable = false)
    private String imageUrl;

    @Column(nullable = false)
    private Integer stock;

    private boolean available = true;

    @ManyToOne(optional = false)
    private Store store;

    public Product(String name, String description, BigDecimal price, String imageUrl, Integer stock, Store store) {
        this(name, description, price, null, imageUrl, stock, store);
    }

    public Product(String name, String description, BigDecimal price, BigDecimal oldPrice,
                   String imageUrl, Integer stock, Store store) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.oldPrice = oldPrice;
        this.imageUrl = imageUrl;
        this.stock = stock;
        this.store = store;
    }
}
