package br.com.entregaja.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity @Table(name="stores")
@Getter @Setter @NoArgsConstructor
public class Store {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false) private String name;
    @Column(nullable=false) private String description;
    @Column(nullable=false) private String imageUrl;
    @Column(nullable=false, precision=8, scale=2) private BigDecimal deliveryFee;
    @Column(nullable=false) private Integer deliveryMinutes;
    @Column(nullable=false) private Double rating;
    @ManyToOne(optional=false) private Category category;
    private boolean active=true;
    public Store(String name,String description,String imageUrl,BigDecimal deliveryFee,Integer deliveryMinutes,Double rating,Category category){this.name=name;this.description=description;this.imageUrl=imageUrl;this.deliveryFee=deliveryFee;this.deliveryMinutes=deliveryMinutes;this.rating=rating;this.category=category;}
}
