package com.inventario.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.inventario.backend.model.VentaDetalle;

public interface VentaDetalleRepository extends JpaRepository<VentaDetalle, Long> {
    List<VentaDetalle> findByDocumentoId(Long documentoId);
}