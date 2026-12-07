package com.inventario.backend.repository;
import com.inventario.backend.model.RevisionCierre;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
public interface RevisionCierreRepository extends JpaRepository<RevisionCierre,Long> {
 List<RevisionCierre> findByFechaOrderByIdDesc(LocalDate fecha);
}
