package com.inventario.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.inventario.backend.model.RecetaDetalle;

public interface RecetaDetalleRepository extends JpaRepository<RecetaDetalle, Long> {
    List<RecetaDetalle> findByProductoVendibleId(Long productoVendibleId);
}