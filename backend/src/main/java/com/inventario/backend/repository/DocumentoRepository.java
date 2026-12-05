package com.inventario.backend.repository;

import com.inventario.backend.model.Documento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DocumentoRepository extends JpaRepository<Documento, Long> {
    List<Documento> findByFecha(LocalDate fecha);

    Optional<Documento> findByFechaAndTurno(LocalDate fecha, String turno);

    List<Documento> findAllByOrderByFechaDescIdDesc();

    @Query("select distinct d.fecha from Documento d where d.fecha >= :desde")
    List<LocalDate> fechasDesde(@Param("desde") LocalDate desde);

    @Query("select min(d.fecha) from Documento d")
    Optional<LocalDate> primeraFecha();
}
