package com.inventario.backend.model;

import jakarta.persistence.*;
import lombok.Data;

/** Nombre alterno (o con error de tipeo) del POS que apunta a un ProductoVendible real. */
@Entity
@Table(name = "producto_vendible_alias")
@Data
public class ProductoVendibleAlias {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String nombreComoApareceEnPdf;

    @ManyToOne
    @JoinColumn(name = "producto_vendible_id", nullable = false)
    private ProductoVendible productoVendible;
}
