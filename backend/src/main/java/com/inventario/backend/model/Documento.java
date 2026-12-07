package com.inventario.backend.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Un PDF de ventas cargado (un turno/caja de un día). */
@Entity
@Table(name = "documentos")
@Data
public class Documento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false)
    private String turno;

    @Column(nullable = false)
    private String nombreArchivo;

    @Column(nullable = false)
    private LocalDateTime fechaCarga;

    @Column(precision = 18, scale = 2)
    private java.math.BigDecimal totalVenta;
}
