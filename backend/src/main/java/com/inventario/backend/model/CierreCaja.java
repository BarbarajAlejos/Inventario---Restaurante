package com.inventario.backend.model;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;
@Entity @Data @Table(name="cierres_caja")
public class CierreCaja {
 @Id private LocalDate fecha;
 @Version private Long version;
 @Column(nullable=false,length=30000) private String contenido;
 @Column(nullable=false) private LocalDateTime actualizado;
 @Column(nullable=false) private String usuario;
}
