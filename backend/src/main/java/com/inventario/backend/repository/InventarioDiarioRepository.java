package com.inventario.backend.repository;

import com.inventario.backend.model.InventarioDiario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface InventarioDiarioRepository extends JpaRepository<InventarioDiario, Long> {
    List<InventarioDiario> findByFecha(LocalDate fecha);
    List<InventarioDiario> findByProductoId(Long id);

    List<InventarioDiario> findByFechaBetweenOrderByFechaAsc(LocalDate desde, LocalDate hasta);

    /** Última fila anterior a la fecha dada: de ahí sale el "viene" aunque haya días sin registro. */
    Optional<InventarioDiario> findFirstByProductoIdAndFechaLessThanOrderByFechaDesc(Long productoId, LocalDate fecha);

    @Query("select distinct i.fecha from InventarioDiario i where i.fecha >= :desde")
    List<LocalDate> fechasDesde(@Param("desde") LocalDate desde);

    @Query("select min(i.fecha) from InventarioDiario i")
    Optional<LocalDate> primeraFecha();

    @Query("select max(i.fecha) from InventarioDiario i")
    Optional<LocalDate> ultimaFecha();
}
