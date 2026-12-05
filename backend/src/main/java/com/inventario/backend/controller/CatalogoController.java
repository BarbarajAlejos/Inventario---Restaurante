package com.inventario.backend.controller;

import com.inventario.backend.dto.Dtos.AliasDto;
import com.inventario.backend.dto.Dtos.AliasRequest;
import com.inventario.backend.dto.Dtos.GuardarRecetaRequest;
import com.inventario.backend.dto.Dtos.NombreRequest;
import com.inventario.backend.dto.Dtos.RecetaDto;
import com.inventario.backend.service.CatalogoService;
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

@RestController
@RequestMapping("/api")
public class CatalogoController {

    private final CatalogoService service;

    public CatalogoController(CatalogoService service) {
        this.service = service;
    }

    @GetMapping("/recetas")
    public List<RecetaDto> recetas() {
        return service.listarRecetas();
    }

    @PostMapping("/recetas")
    public RecetaDto crearVendible(@RequestBody NombreRequest req) {
        return service.crearVendible(req.nombre());
    }

    @PutMapping("/recetas/{id}")
    public RecetaDto guardarReceta(@PathVariable("id") Long id, @RequestBody GuardarRecetaRequest req) {
        return service.guardarReceta(id, req.lineas());
    }

    @DeleteMapping("/recetas/{id}")
    public ResponseEntity<Void> eliminarVendible(@PathVariable("id") Long id) {
        service.eliminarVendible(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/alias")
    public List<AliasDto> alias() {
        return service.listarAlias();
    }

    @PostMapping("/alias")
    public AliasDto crearAlias(@RequestBody AliasRequest req) {
        return service.crearAlias(req.alias(), req.productoVendibleId());
    }

    @DeleteMapping("/alias/{id}")
    public ResponseEntity<Void> eliminarAlias(@PathVariable("id") Long id) {
        service.eliminarAlias(id);
        return ResponseEntity.noContent().build();
    }
}
