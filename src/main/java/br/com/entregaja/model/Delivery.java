package br.com.entregaja.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

/** Acompanhamento da entrega: rota, entregador, progresso e previsao. */
@Entity
@Table(name = "deliveries", uniqueConstraints = @UniqueConstraint(columnNames = "order_id"))
@Getter
@Setter
@NoArgsConstructor
public class Delivery {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "courier_id", nullable = false)
    private Courier courier;

    @Column(name = "store_latitude", nullable = false)
    private Double storeLatitude;

    @Column(name = "store_longitude", nullable = false)
    private Double storeLongitude;

    @Column(name = "customer_latitude", nullable = false)
    private Double customerLatitude;

    @Column(name = "customer_longitude", nullable = false)
    private Double customerLongitude;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DeliveryStatus status = DeliveryStatus.WAITING;

    /** Progresso de 0 a 100 sobre a rota loja -> cliente. */
    @Column(nullable = false)
    private Double progress = 0.0;

    @Column(name = "eta_at")
    private OffsetDateTime etaAt;

    @Column(name = "started_at")
    private OffsetDateTime startedAt;

    @Column(name = "delivered_at")
    private OffsetDateTime deliveredAt;

    @Column(name = "distance_km")
    private Double distanceKm;

    public Delivery(CustomerOrder order, Courier courier, Double storeLatitude, Double storeLongitude,
                    Double customerLatitude, Double customerLongitude, OffsetDateTime etaAt, Double distanceKm) {
        this.order = order;
        this.courier = courier;
        this.storeLatitude = storeLatitude;
        this.storeLongitude = storeLongitude;
        this.customerLatitude = customerLatitude;
        this.customerLongitude = customerLongitude;
        this.etaAt = etaAt;
        this.distanceKm = distanceKm;
        this.startedAt = OffsetDateTime.now();
    }
}
