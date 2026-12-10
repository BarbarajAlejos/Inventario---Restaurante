package com.inventario.backend.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;
@Entity @Getter @Setter
public class CambioCaja {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    private Long registroId;
    private LocalDateTime momento;
    private String usuario;
    @Column(columnDefinition="text") private String motivo;
    @Column(columnDefinition="text") private String anterior;
}
