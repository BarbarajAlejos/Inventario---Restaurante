
package com.inventario.backend.model;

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
@Table(name = "producto_vendible_alias")
@Data
public class ProductoVendibleAlias {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String nombreComoApareceEnPdf; // ej: "CHURRAASCO 300G"

    @ManyToOne
    @JoinColumn(name = "producto_vendible_id", nullable = false)
    private ProductoVendible productoVendible; // apunta al producto real
}