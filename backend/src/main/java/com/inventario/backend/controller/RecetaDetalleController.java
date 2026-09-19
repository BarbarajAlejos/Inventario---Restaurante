package com.inventario.backend.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.inventario.backend.model.RecetaDetalle;
import com.inventario.backend.repository.RecetaDetalleRepository;

@RestController
@RequestMapping("/api/receta-detalle")
public class RecetaDetalleController {

    @Autowired
    private RecetaDetalleRepository recetaDetalleRepository;

    @GetMapping("/producto-vendible/{id}")
    public List<RecetaDetalle> buscarPorProductoVendible(@PathVariable Long id) {
        return recetaDetalleRepository.findByProductoVendibleId(id);
    }

    @PostMapping
    public RecetaDetalle crear(@RequestBody RecetaDetalle recetaDetalle) {
        return recetaDetalleRepository.save(recetaDetalle);
    }
}