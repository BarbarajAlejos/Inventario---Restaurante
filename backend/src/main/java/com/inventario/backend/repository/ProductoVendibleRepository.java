package com.inventario.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.inventario.backend.model.ProductoVendible;

public interface ProductoVendibleRepository extends JpaRepository<ProductoVendible, Long> {
    Optional<ProductoVendible> findByNombre(String nombre);
}