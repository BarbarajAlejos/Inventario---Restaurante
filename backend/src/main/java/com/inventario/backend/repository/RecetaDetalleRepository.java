package com.inventario.backend.repository;

import com.inventario.backend.model.RecetaDetalle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RecetaDetalleRepository extends JpaRepository<RecetaDetalle, Long> {
    List<RecetaDetalle> findByProductoVendibleId(Long productoVendibleId);

    void deleteByProductoVendibleId(Long productoVendibleId);
}
