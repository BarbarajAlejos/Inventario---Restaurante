package com.inventario.backend.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.inventario.backend.model.InventarioDiario;

public interface InventarioDiarioRepository extends JpaRepository<InventarioDiario, Long> {
    List<InventarioDiario> findByFecha(LocalDate fecha);
    Optional<InventarioDiario> findByFechaAndProductoId(LocalDate fecha, Long productoId);
}