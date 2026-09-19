package com.inventario.backend.model;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;

@Entity
@Table(name = "inventario_diario")
@Data
public class InventarioDiario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate fecha;

    @ManyToOne
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @Column(nullable = false)
    private Integer stockInicial; // lo que quedó el día anterior

    @Column(nullable = false)
    private Integer entradas; // compras/ingresos del día

    @Column(nullable = false)
    private Integer salidas; // consumido según ventas

    @Column(nullable = false)
    private Integer stockFinal; // stockInicial + entradas - salidas
}