package com.inventario.backend.model;
import jakarta.persistence.*;
import lombok.Data;
@Entity @Table(name="grupos_producto") @Data
public class GrupoProducto {
 @Id @Column(length=60) private String nombre;
 @Column(nullable=false) private int orden;
}
