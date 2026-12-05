package com.inventario.backend.model;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Una fila de la hoja de inventario: un producto en un día.
 * stockFinal = stockInicial + entradas - salidas - salidasManuales + ajuste
 */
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

    /** Viene: lo que quedó el último día anterior (o el stock inicial del producto). */
    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal stockInicial = BigDecimal.ZERO;

    /** Indica que Viene fue editado manualmente para este día. */
    @Column(name = "viene_editado", nullable = false)
    private boolean vieneEditado = false;

    /** Comentario más reciente del ajuste, solo para mostrarlo en la hoja. */
    @Transient
    private String comentarioAjuste;

    @Transient
    private String comentarioViene;

    /** Entra: compras o ingresos, se digitan a mano. */
    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal entradas = BigDecimal.ZERO;

    /** Sale calculado automáticamente a partir de las ventas y las recetas. */
    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal salidas = BigDecimal.ZERO;

    /** Sale registrado a mano (por ejemplo, botellas de licor abiertas). */
    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal salidasManuales = BigDecimal.ZERO;

    /** Corrección (+/-) después de un conteo físico; es el numerito que se anota junto al total. */
    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal ajuste = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal stockFinal = BigDecimal.ZERO;
}
