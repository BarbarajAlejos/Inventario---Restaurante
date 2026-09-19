package com.inventario.backend.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.inventario.backend.model.ProductoVendibleAlias;
import com.inventario.backend.repository.ProductoVendibleAliasRepository;

@RestController
@RequestMapping("/api/alias")
public class ProductoVendibleAliasController {

    @Autowired
    private ProductoVendibleAliasRepository aliasRepository;

    @PostMapping
    public ProductoVendibleAlias crear(@RequestBody ProductoVendibleAlias alias) {
        return aliasRepository.save(alias);
    }
}