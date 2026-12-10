package com.inventario.backend.controller;

import com.inventario.backend.model.Producto;
import com.inventario.backend.service.ProductoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;

@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    private final ProductoService service;

    public ProductoController(ProductoService service) {
        this.service = service;
    }

    @GetMapping
    public List<Producto> listar() {
        return service.listar();
    }

    @PostMapping
    public Producto crear(@RequestBody Producto producto) {
        return service.crear(producto);
    }

    @PostMapping("/bulk")
    public List<Producto> crearVarios(@RequestBody List<Producto> productos) {
        return service.crearVarios(productos);
    }

    @PutMapping("/{id}")
    public Producto actualizar(@PathVariable("id") Long id, @RequestBody Producto producto, HttpSession session) {
        return service.actualizar(id, producto);
    }

    @PutMapping("/{id}/identidad")
    public Producto identidad(@PathVariable("id") Long id, @RequestBody java.util.Map<String,String> datos) { return service.identidad(id, datos.get("nombre"), datos.get("categoria")); }

    @PutMapping("/{id}/estado")
    public Producto estado(@PathVariable("id") Long id, @RequestBody java.util.Map<String,Boolean> datos) { return service.estado(id, Boolean.TRUE.equals(datos.get("activo"))); }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
