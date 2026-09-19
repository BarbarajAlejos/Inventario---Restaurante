package com.inventario.backend.controller;

import com.inventario.backend.service.ProcesadorPdfVentasService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/pdf")
public class PdfController {

    @Autowired
    private ProcesadorPdfVentasService procesadorPdfVentasService;

    @PostMapping("/procesar")
    public ProcesadorPdfVentasService.ResultadoProcesamiento procesar(
            @RequestParam("archivo") MultipartFile archivo,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam String turno) throws IOException {
        return procesadorPdfVentasService.procesar(archivo, fecha, turno);
    }
}