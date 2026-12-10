package com.inventario.backend.model;
import jakarta.persistence.*;
import lombok.*;
@Entity @Getter @Setter
public class AsignacionCaja {
    @Id private Long documentoId;
    @Column(nullable=false) private Long registroId;
}
