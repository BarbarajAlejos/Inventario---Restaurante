package com.inventario.backend.dto;

/** Una línea del informe de ventas ya interpretada. */
public record LineaVentaExtraida(String categoria, String descripcion, int cantidadVendida) {
}
