package com.inventario.backend.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.Data;

/** Insumo real que se controla en el inventario (Churrasco, Chorizos, Gaseosa...). */
@Entity
@Table(name = "productos")
@Data
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String nombre;

    /** Cantidad contada antes del primer día en el sistema (punto de partida del historial). */
    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal stockActual = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal stockMinimo = BigDecimal.TEN;

    /** Solo para agrupar en pantalla: "Carnes y proteínas", "Bebidas y licores". */
    @Column(length = 60)
    private String categoria;
}
