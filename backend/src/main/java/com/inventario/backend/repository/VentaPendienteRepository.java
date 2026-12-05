package com.inventario.backend.repository;

import com.inventario.backend.model.VentaPendiente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VentaPendienteRepository extends JpaRepository<VentaPendiente, Long> {
    List<VentaPendiente> findByDocumentoId(Long documentoId);

    void deleteByDocumentoId(Long documentoId);

    List<VentaPendiente> findAllByOrderByIdAsc();
}
