package com.inventario.backend.model;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
@Entity @Data
public class LimpiezaInventario {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 private LocalDate fecha;
 private String usuario;
 private boolean deshecha;
 @Column(length=1000000) private String respaldo;
 @Column(length=1000000) private String estadoPosterior;
}
