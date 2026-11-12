package br.com.entregaja.model;

import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name="categories")
@Getter @Setter @NoArgsConstructor
public class Category {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, unique=true, length=60) private String name;
    @Column(length=12) private String emoji;
    public Category(String name, String emoji) { this.name=name; this.emoji=emoji; }
}
