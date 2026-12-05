package com.inventario.backend.repository;

import com.inventario.backend.model.VentaDetalle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VentaDetalleRepository extends JpaRepository<VentaDetalle, Long> {
    List<VentaDetalle> findByDocumentoId(Long documentoId);

    void deleteByDocumentoId(Long documentoId);
}
