package com.inventario.backend.repository;
import com.inventario.backend.model.CambioCaja;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CambioCajaRepository extends JpaRepository<CambioCaja,Long> {
    List<CambioCaja> findByRegistroIdOrderByIdDesc(Long registroId);
}
