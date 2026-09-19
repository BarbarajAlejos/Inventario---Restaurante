package com.inventario.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.inventario.backend.model.ProductoVendibleAlias;

public interface ProductoVendibleAliasRepository extends JpaRepository<ProductoVendibleAlias, Long> {
    Optional<ProductoVendibleAlias> findByNombreComoApareceEnPdf(String nombre);
}