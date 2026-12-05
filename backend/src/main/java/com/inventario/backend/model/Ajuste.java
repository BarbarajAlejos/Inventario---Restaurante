package com.inventario.backend.model;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Bitácora de correcciones manuales: qué calculó el sistema, qué se contó y por qué. */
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

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal cantidadCalculada;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal cantidadReal;

    @Column(nullable = true)
    private String motivo;

    @Column(nullable = false)
    private LocalDateTime fechaAjuste;

    /** CONTEO_REAL o SALIDA_MANUAL. Los registros antiguos se interpretan como CONTEO_REAL. */
    @Column(length = 30)
    private String tipo;

    /** Usuario que registró el cambio (CAJA o ADMIN). */
    @Column(length = 30)
    private String usuario;
}
