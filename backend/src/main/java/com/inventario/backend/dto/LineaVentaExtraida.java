package com.inventario.backend.dto;

import lombok.Data;

@Data
public class LineaVentaExtraida {
    private String categoria;
    private String descripcion;
    private Integer cantidadVendida;
}