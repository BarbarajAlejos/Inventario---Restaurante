package com.inventario.backend.model;

import jakarta.persistence.*;
import java.time.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Getter @Setter
@Table(name="registros_caja", uniqueConstraints=@UniqueConstraint(columnNames={"fecha","borrador_usuario"}))
public class RegistroCaja {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Version private Long version;
    @Column(unique=true) private LocalDate fechaLegada;
    @Column(nullable=false) private LocalDate fecha;
    @Column(name="borrador_usuario") private String borradorUsuario;
    @Column(nullable=false) private String usuario;
    private LocalDateTime finalizado;
    @Column(columnDefinition="text") private String contenido;
    @Column(columnDefinition="text") private String documentos;
    @Column(columnDefinition="text") private String documentosDia;
    @Column(columnDefinition="text") private String confirmacion;
    private java.math.BigDecimal ventaManualDia;
}
