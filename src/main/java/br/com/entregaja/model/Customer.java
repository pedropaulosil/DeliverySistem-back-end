package br.com.entregaja.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

/** Cliente cadastrado. Não guarda senha nem dados de cartão. */
@Entity
@Table(name = "customers", uniqueConstraints = @UniqueConstraint(columnNames = "email"))
@Getter
@Setter
@NoArgsConstructor
public class Customer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 180)
    private String email;

    @Column(length = 30)
    private String phone;

    /** CPF/CNPJ opcional, armazenado somente se o cliente informar. */
    @Column(length = 20)
    private String document;

    @Column(length = 300)
    private String address;

    @Column
    private Double latitude;

    @Column
    private Double longitude;

    /** Vinculo opcional com a conta de login; pedidos de visitantes nao tem conta. */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "app_user_id", unique = true)
    private AppUser appUser;

    @Column(nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public Customer(String name, String email, String phone, String address, Double latitude, Double longitude) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
