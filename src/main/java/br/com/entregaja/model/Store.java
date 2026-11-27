package br.com.entregaja.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name = "stores")
@Getter
@Setter
@NoArgsConstructor
public class Store {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false)
    private String imageUrl;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal deliveryFee;

    @Column(nullable = false)
    private Integer deliveryMinutes;

    /** Limite superior do prazo; nulo em registros antigos usa minutes + 10 no cliente. */
    @Column
    private Integer deliveryMaxMinutes;

    @Column(nullable = false)
    private Double rating;

    @ManyToOne(optional = false)
    private Category category;

    /** Ex.: "R$ 5 off". Texto curto exibido no cartão da loja. */
    @Column(length = 40)
    private String offerLabel;

    @Column(length = 300)
    private String address;

    @Column
    private Double latitude;

    @Column
    private Double longitude;

    private boolean active = true;

    public Store(String name, String description, String imageUrl, BigDecimal deliveryFee,
                 Integer deliveryMinutes, Double rating, Category category) {
        this(name, description, imageUrl, deliveryFee, deliveryMinutes, deliveryMinutes + 10,
                rating, category, null, null, null, null);
    }

    public Store(String name, String description, String imageUrl, BigDecimal deliveryFee,
                 Integer deliveryMinutes, Integer deliveryMaxMinutes, Double rating,
                 Category category, String offerLabel) {
        this(name, description, imageUrl, deliveryFee, deliveryMinutes, deliveryMaxMinutes,
                rating, category, offerLabel, null, null, null);
    }

    public Store(String name, String description, String imageUrl, BigDecimal deliveryFee,
                 Integer deliveryMinutes, Integer deliveryMaxMinutes, Double rating,
                 Category category, String offerLabel, String address, Double latitude, Double longitude) {
        this.name = name;
        this.description = description;
        this.imageUrl = imageUrl;
        this.deliveryFee = deliveryFee;
        this.deliveryMinutes = deliveryMinutes;
        this.deliveryMaxMinutes = deliveryMaxMinutes;
        this.rating = rating;
        this.category = category;
        this.offerLabel = offerLabel;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
