package com.inventario.backend.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "ventas_detalle")
@Data
public class VentaDetalle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "documento_id", nullable = false)
    private Documento documento;

    @ManyToOne
    @JoinColumn(name = "producto_vendible_id", nullable = false)
    private ProductoVendible productoVendible;

    @Column(nullable = false)
    private Integer cantidadVendida;
}
