package br.com.entregaja.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "couriers")
@Getter
@Setter
@NoArgsConstructor
public class Courier {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 40)
    private String vehicle = "Moto";

    private boolean active = true;

    @Column
    private Double latitude;

    @Column
    private Double longitude;

    public Courier(String name, String vehicle, Double latitude, Double longitude) {
        this.name = name;
        this.vehicle = vehicle;
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
