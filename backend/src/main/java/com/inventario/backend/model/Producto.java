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

    @Column(nullable = false, columnDefinition = "boolean default true")
    private boolean activo = true;
    private java.time.LocalDate inactivoDesde;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "producto_periodos_inactivos", joinColumns = @JoinColumn(name = "producto_id"))
    private java.util.List<PeriodoInactivo> periodosInactivos = new java.util.ArrayList<>();

    @Embeddable
    @Data
    public static class PeriodoInactivo {
        private java.time.LocalDate desde;
        private java.time.LocalDate hasta;
    }

    public static java.time.LocalDate lunesSiguiente(java.time.LocalDate fecha) {
        return fecha.with(java.time.temporal.TemporalAdjusters.next(java.time.DayOfWeek.MONDAY));
    }

    public boolean visibleEn(java.time.LocalDate fecha) {
        if (!activo && inactivoDesde != null && !fecha.isBefore(lunesSiguiente(inactivoDesde))) return false;
        if (!activo && inactivoDesde == null) return false;
        return periodosInactivos.stream().noneMatch(p -> !fecha.isBefore(p.getDesde()) && fecha.isBefore(p.getHasta()));
    }
}
