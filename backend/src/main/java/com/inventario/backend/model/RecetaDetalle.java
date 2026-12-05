package com.inventario.backend.model;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;

/** Una línea de receta: cuántas unidades de un Producto consume un ProductoVendible. */
@Entity
@Table(name = "receta_detalle")
@Data
public class RecetaDetalle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "producto_vendible_id", nullable = false)
    private ProductoVendible productoVendible;

    @ManyToOne
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal cantidad;
}
