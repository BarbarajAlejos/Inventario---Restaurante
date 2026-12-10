package com.inventario.backend.repository;

import com.inventario.backend.model.Ajuste;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AjusteRepository extends JpaRepository<Ajuste, Long> {
    boolean existsByInventarioDiarioId(Long id);
    java.util.Optional<Ajuste> findTopByInventarioDiarioIdOrderByIdDesc(Long id);
    java.util.Optional<Ajuste> findTopByInventarioDiarioIdAndTipoOrderByFechaAjusteDesc(Long inventarioDiarioId, String tipo);

    @Query("""
        select a from Ajuste a
        join a.inventarioDiario i
        where i.producto.id = :productoId
        order by a.fechaAjuste desc
        """)
    List<Ajuste> historialPorProducto(@Param("productoId") Long productoId);
}
