package com.inventario.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Objetos que viajan entre la API y el frontend. */
public final class Dtos {

    private Dtos() {
    }

    // ----- PDF / ventas -----
    public record LineaPrevia(String categoria, String descripcion, int cantidad,
                              boolean reconocida, String productoVendible) {
    }

    public record Previsualizacion(LocalDate fechaDetectada, int totalLineas, int totalUnidades,
                                   int noReconocidas, List<LineaPrevia> lineas) {
    }

    public record ResultadoProcesamiento(Long documentoId, LocalDate fecha, String turno,
                                         boolean reemplazoAnterior, int ventasCreadas, int unidadesVendidas,
                                         int pendientes, List<String> productosNoResueltos) {
    }

    public record DocumentoResumen(Long id, LocalDate fecha, String turno, String nombreArchivo,
                                   LocalDateTime fechaCarga, int lineas, int unidades, int pendientes) {
    }

    public record PendienteDto(Long id, Long documentoId, LocalDate fecha, String turno, String categoria,
                               String descripcion, Integer cantidadVendida) {
    }

    public record AsignarRequest(String descripcion, Long productoVendibleId) {
    }

    public record DescripcionRequest(String descripcion) {
    }

    // ----- Catálogo / recetas -----
    public record LineaReceta(Long productoId, String productoNombre, BigDecimal cantidad) {
    }

    public record RecetaDto(Long id, String nombre, List<LineaReceta> lineas) {
    }

    public record LineaRecetaRequest(Long productoId, BigDecimal cantidad) {
    }

    public record GuardarRecetaRequest(List<LineaRecetaRequest> lineas) {
    }

    public record NombreRequest(String nombre) {
    }

    public record AliasDto(Long id, String alias, Long productoVendibleId, String productoVendibleNombre) {
    }

    public record AliasRequest(String alias, Long productoVendibleId) {
    }

    // ----- Inventario -----
    public record ManualRequest(LocalDate fecha, Long productoId, BigDecimal viene, BigDecimal entradas,
                                BigDecimal salidasManuales, BigDecimal conteoReal, String motivo) {
    }

    public record Rango(LocalDate primera, LocalDate ultima) {
    }

    public record AjusteHistorialDto(Long id, LocalDate fechaInventario, LocalDateTime fechaAjuste,
                                     String tipo, BigDecimal cantidadAnterior, BigDecimal cantidadNueva,
                                     BigDecimal diferencia, String motivo, String usuario) {
    }
}
