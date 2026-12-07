package com.inventario.backend.model;

import jakarta.persistence.*;
import lombok.Data;

/** Nombre tal como aparece en el informe del POS (BANDEJA, CHURRASCO 300G...). */
@Entity
@Table(name = "productos_vendibles")
@Data
public class ProductoVendible {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String nombre;
}
