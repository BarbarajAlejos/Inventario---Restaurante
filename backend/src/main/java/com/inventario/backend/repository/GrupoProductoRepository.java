package com.inventario.backend.repository;
import com.inventario.backend.model.GrupoProducto;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface GrupoProductoRepository extends JpaRepository<GrupoProducto,String> {
 List<GrupoProducto> findAllByOrderByOrdenAscNombreAsc();
}
