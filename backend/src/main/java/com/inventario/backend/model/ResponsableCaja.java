package com.inventario.backend.model;
import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
@Entity @Getter @Setter
public class ResponsableCaja {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false) private String nombre;
    private boolean activo;
    @JsonIgnore @Column(nullable=false) private String pinHash;
}
