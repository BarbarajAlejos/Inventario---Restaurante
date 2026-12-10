package com.inventario.backend.repository;
import com.inventario.backend.model.RegistroCaja;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.*;
public interface RegistroCajaRepository extends JpaRepository<RegistroCaja,Long> {
    Optional<RegistroCaja> findByFechaAndBorradorUsuario(LocalDate fecha,String usuario);
    Optional<RegistroCaja> findFirstByFechaAndFinalizadoIsNotNullOrderByFinalizadoDesc(LocalDate fecha);
    List<RegistroCaja> findByFechaAndFinalizadoIsNotNull(LocalDate fecha);
    List<RegistroCaja> findByBorradorUsuarioOrderByFechaDesc(String usuario);
    boolean existsByFechaLegada(LocalDate fecha);
    List<RegistroCaja> findByFinalizadoIsNotNullOrderByFechaDescFinalizadoDesc();
}
