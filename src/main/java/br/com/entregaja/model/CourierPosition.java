package br.com.entregaja.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

/** Historico de posicoes do entregador, usado pelo mini mapa. */
@Entity
@Table(name = "courier_positions", indexes = @Index(name = "idx_pos_delivery_time", columnList = "delivery_id, recorded_at"))
@Getter
@Setter
@NoArgsConstructor
public class CourierPosition {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "delivery_id", nullable = false)
    private Delivery delivery;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "courier_id", nullable = false)
    private Courier courier;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    @Column(nullable = false)
    private OffsetDateTime recordedAt = OffsetDateTime.now();

    public CourierPosition(Delivery delivery, Courier courier, Double latitude, Double longitude) {
        this.delivery = delivery;
        this.courier = courier;
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
