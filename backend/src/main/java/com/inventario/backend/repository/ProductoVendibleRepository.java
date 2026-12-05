package com.inventario.backend.repository;

import com.inventario.backend.model.ProductoVendible;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProductoVendibleRepository extends JpaRepository<ProductoVendible, Long> {
    Optional<ProductoVendible> findByNombre(String nombre);
}
