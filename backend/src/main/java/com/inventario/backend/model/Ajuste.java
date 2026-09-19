package com.inventario.backend.model;

import java.time.LocalDateTime;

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
@Table(name = "ajustes")
@Data
public class Ajuste {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "inventario_diario_id", nullable = false)
    private InventarioDiario inventarioDiario;

    @Column(nullable = false)
    private Integer cantidadCalculada; // lo que dio el sistema

    @Column(nullable = false)
    private Integer cantidadReal; // lo que el usuario dice que hay de verdad

    @Column(nullable = false)
    private String motivo; // ej: "Merma", "Error de conteo", "Producto dañado"

    @Column(nullable = false)
    private LocalDateTime fechaAjuste;
}