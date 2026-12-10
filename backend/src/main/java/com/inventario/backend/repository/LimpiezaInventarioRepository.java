package com.inventario.backend.repository;
import com.inventario.backend.model.LimpiezaInventario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.Optional;
public interface LimpiezaInventarioRepository extends JpaRepository<LimpiezaInventario,Long> {
 Optional<LimpiezaInventario> findFirstByFechaAndDeshechaFalseOrderByIdDesc(LocalDate fecha);
}
