package com.inventario.backend.controller;

import com.inventario.backend.dto.Dtos.AsignarRequest;
import com.inventario.backend.dto.Dtos.DescripcionRequest;
import com.inventario.backend.dto.Dtos.DocumentoResumen;
import com.inventario.backend.dto.Dtos.PendienteDto;
import com.inventario.backend.dto.Dtos.Previsualizacion;
import com.inventario.backend.dto.Dtos.ResultadoProcesamiento;
import com.inventario.backend.service.VentasService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class VentasController {

    private final VentasService service;

    public VentasController(VentasService service) {
        this.service = service;
    }

    @PostMapping("/pdf/previsualizar")
    public Previsualizacion previsualizar(@RequestParam("archivo") MultipartFile archivo) throws IOException {
        return service.previsualizar(archivo);
    }

    @PostMapping("/pdf/procesar")
    public ResultadoProcesamiento procesar(
            @RequestParam("archivo") MultipartFile archivo,
            @RequestParam("turno") String turno,
            @RequestParam(value = "fecha", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) throws IOException {
        return service.procesar(archivo, fecha, turno);
    }

    @GetMapping("/documentos")
    public List<DocumentoResumen> documentos() {
        return service.listarDocumentos();
    }

    @DeleteMapping("/documentos/{id}")
    public ResponseEntity<Void> eliminarDocumento(@PathVariable("id") Long id) {
        service.eliminarDocumento(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/pendientes")
    public List<PendienteDto> pendientes() {
        return service.listarPendientes();
    }

    @PostMapping("/pendientes/asignar")
    public Map<String, Integer> asignar(@RequestBody AsignarRequest req) {
        return Map.of("resueltas", service.asignar(req.descripcion(), req.productoVendibleId()));
    }

    @PostMapping("/pendientes/crear-vendible")
    public Map<String, Integer> crearVendible(@RequestBody DescripcionRequest req) {
        return Map.of("resueltas", service.crearVendibleDesdePendiente(req.descripcion()));
    }

    @PostMapping("/pendientes/ignorar")
    public Map<String, Integer> ignorar(@RequestBody DescripcionRequest req) {
        return Map.of("eliminadas", service.ignorar(req.descripcion()));
    }
}
