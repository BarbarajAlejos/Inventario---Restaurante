package com.inventario.backend.model;
import jakarta.persistence.*;
import lombok.Data;
import java.time.*;
@Entity @Data @Table(name="revisiones_cierre")
public class RevisionCierre {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 private LocalDate fecha;
 private LocalDateTime momento;
 private String usuario;
 @Column(length=2000) private String motivo;
 @Column(length=30000) private String anterior;
}
