package br.com.entregaja.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalTime;

@Entity
@Table(name = "coupons")
@Getter
@Setter
@NoArgsConstructor
public class Coupon {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(length = 300)
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal discountValue;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal minOrderValue = BigDecimal.ZERO;

    /** Nome da categoria elegível; nulo vale para qualquer loja. */
    @Column(length = 60)
    private String categoryScope;

    /** Horário em que o código passa a valer; nulo significa disponível sempre. */
    private LocalTime releaseTime;

    private boolean active = true;

    public Coupon(String code, String title, String description, BigDecimal discountValue,
                  BigDecimal minOrderValue, String categoryScope, LocalTime releaseTime) {
        this.code = code;
        this.title = title;
        this.description = description;
        this.discountValue = discountValue;
        this.minOrderValue = minOrderValue;
        this.categoryScope = categoryScope;
        this.releaseTime = releaseTime;
    }

    public String offerLabel() {
        return "R$ " + discountValue.toPlainString() + " off";
    }
}
