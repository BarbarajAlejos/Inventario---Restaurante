package com.inventario.backend.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.inventario.backend.model.InventarioDiario;
import com.inventario.backend.service.InventarioDiarioService;

@RestController
@RequestMapping("/api/inventario-diario")
public class InventarioDiarioController {

    @Autowired
    private InventarioDiarioService inventarioDiarioService;

    @PostMapping("/calcular")
    public List<InventarioDiario> calcular(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return inventarioDiarioService.calcularInventarioDelDia(fecha);
    }
}