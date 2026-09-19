package com.inventario.backend.util;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Component
public class LectorPdfVentas {

    /**
     * Extrae todo el texto plano de un PDF de ventas.
     * Por ahora solo devuelve el texto crudo, sin interpretarlo todavía.
     */
    public String extraerTexto(MultipartFile archivo) throws IOException {
        try (PDDocument documento = Loader.loadPDF(archivo.getBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(documento);
        }
    }
}