package br.com.entregaja.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "promotions")
@Getter
@Setter
@NoArgsConstructor
public class Promotion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(length = 300)
    private String subtitle;

    @Column(length = 40)
    private String badge;

    /** team = destaque vermelho, soft = destaque suave, dark = destaque escuro. */
    @Column(length = 20)
    private String tone = "soft";

    @Column(nullable = false)
    private Integer sortOrder = 0;

    private boolean active = true;

    public Promotion(String title, String subtitle, String badge, String tone, Integer sortOrder) {
        this.title = title;
        this.subtitle = subtitle;
        this.badge = badge;
        this.tone = tone;
        this.sortOrder = sortOrder;
    }
}
