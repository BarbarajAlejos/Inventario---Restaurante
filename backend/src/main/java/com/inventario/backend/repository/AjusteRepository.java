package com.inventario.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.inventario.backend.model.Ajuste;

public interface AjusteRepository extends JpaRepository<Ajuste, Long> {
}