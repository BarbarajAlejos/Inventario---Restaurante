package com.inventario.backend.repository;
import com.inventario.backend.model.CierreCaja;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
public interface CierreCajaRepository extends JpaRepository<CierreCaja,LocalDate> {
 List<CierreCaja> findAllByOrderByFechaDesc();
}
