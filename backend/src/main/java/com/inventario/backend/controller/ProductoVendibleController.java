package com.inventario.backend.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.inventario.backend.model.ProductoVendible;
import com.inventario.backend.service.ProductoVendibleService;

@RestController
@RequestMapping("/api/productos-vendibles")
public class ProductoVendibleController {

    @Autowired
    private ProductoVendibleService productoVendibleService;

    @GetMapping
    public List<ProductoVendible> listarTodos() {
        return productoVendibleService.listarTodos();
    }

    @PostMapping
    public ProductoVendible crear(@RequestBody ProductoVendible productoVendible) {
        return productoVendibleService.guardar(productoVendible);
    }
}