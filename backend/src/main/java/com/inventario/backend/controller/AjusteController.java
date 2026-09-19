package com.inventario.backend.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.inventario.backend.model.Ajuste;
import com.inventario.backend.service.AjusteService;

@RestController
@RequestMapping("/api/ajustes")
public class AjusteController {

    @Autowired
    private AjusteService ajusteService;

    @PostMapping
    public Ajuste crear(@RequestBody Ajuste ajuste) {
        return ajusteService.guardar(ajuste);
    }
}