package com.inventario.backend.controller;

import com.inventario.backend.dto.Dtos.ManualRequest;
import com.inventario.backend.dto.Dtos.AjusteHistorialDto;
import com.inventario.backend.dto.Dtos.Rango;
import com.inventario.backend.model.InventarioDiario;
import com.inventario.backend.service.InventarioService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import jakarta.servlet.http.HttpSession;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/inventario")
public class InventarioController {

    private final InventarioService service;

    public InventarioController(InventarioService service) {
        this.service = service;
    }

    @GetMapping
    public List<InventarioDiario> listar(
            @RequestParam("desde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam("hasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return service.listar(desde, hasta);
    }

    @GetMapping("/alertas")
    public List<InventarioDiario> alertas(
            @RequestParam(value = "fecha", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return service.alertas(fecha);
    }

    @GetMapping("/rango")
    public Rango rango() {
        return service.rango();
    }

    @PostMapping("/recalcular")
    public Map<String, Integer> recalcular(
            @RequestParam("desde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(value = "hasta", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return Map.of("filas", service.recalcularRango(desde, hasta));
    }

    @GetMapping("/productos/{productoId}/historial")
    public List<AjusteHistorialDto> historial(@PathVariable("productoId") Long productoId) {
        return service.historialProducto(productoId);
    }

    @PutMapping("/manual")
    public InventarioDiario manual(@RequestBody ManualRequest req, HttpSession session) {
        return service.registrarManual(req, (String) session.getAttribute("usuario"));
    }
}
