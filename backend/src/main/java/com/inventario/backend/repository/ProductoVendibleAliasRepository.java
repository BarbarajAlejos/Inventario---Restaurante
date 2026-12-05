package com.inventario.backend.repository;

import com.inventario.backend.model.ProductoVendibleAlias;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProductoVendibleAliasRepository extends JpaRepository<ProductoVendibleAlias, Long> {
    Optional<ProductoVendibleAlias> findByNombreComoApareceEnPdf(String nombre);

    void deleteByProductoVendibleId(Long productoVendibleId);
}
