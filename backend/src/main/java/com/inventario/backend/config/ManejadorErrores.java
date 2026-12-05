package com.inventario.backend.config;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.io.IOException;
import java.util.Map;

/** Convierte los errores en mensajes claros ({"mensaje": "..."}) que el frontend muestra tal cual. */
@RestControllerAdvice
public class ManejadorErrores {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> datosInvalidos(IllegalArgumentException e) {
        return responder(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> integridad(DataIntegrityViolationException e) {
        return responder(HttpStatus.CONFLICT,
                "No se pudo completar: el nombre ya existe o hay datos (recetas, ventas, historial) que dependen de este registro.");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, String>> archivoGrande(MaxUploadSizeExceededException e) {
        return responder(HttpStatus.PAYLOAD_TOO_LARGE, "El archivo es demasiado grande (máximo 10 MB).");
    }

    @ExceptionHandler(IOException.class)
    public ResponseEntity<Map<String, String>> lecturaPdf(IOException e) {
        return responder(HttpStatus.BAD_REQUEST, "No pude leer el archivo. ¿Es un PDF válido? (" + e.getMessage() + ")");
    }

    private ResponseEntity<Map<String, String>> responder(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).body(Map.of("mensaje", mensaje == null ? "Error" : mensaje));
    }
}
