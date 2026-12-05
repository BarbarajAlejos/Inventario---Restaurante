package com.inventario.backend.model;

import jakarta.persistence.*;
import lombok.Data;

/** Línea del PDF cuyo nombre no se reconoció; espera a que alguien la asigne a un producto. */
@Entity
@Table(name = "ventas_pendientes")
@Data
public class VentaPendiente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "documento_id", nullable = false)
    private Documento documento;

    @Column(nullable = false)
    private String categoria;

    @Column(nullable = false)
    private String descripcion;

    @Column(nullable = false)
    private Integer cantidadVendida;
}
