package com.inventario.backend.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.inventario.backend.model.VentaDetalle;
import com.inventario.backend.service.VentaDetalleService;

@RestController
@RequestMapping("/api/ventas-detalle")
public class VentaDetalleController {

    @Autowired
    private VentaDetalleService ventaDetalleService;

    @PostMapping
    public VentaDetalle crear(@RequestBody VentaDetalle ventaDetalle) {
        return ventaDetalleService.guardar(ventaDetalle);
    }

    @GetMapping("/documento/{id}")
    public List<VentaDetalle> buscarPorDocumento(@PathVariable Long id) {
        return ventaDetalleService.buscarPorDocumento(id);
    }
}