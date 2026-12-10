package com.inventario.backend.config;

import com.inventario.backend.controller.RegistrosCajaController.Formulario;
import com.inventario.backend.controller.RegistrosCajaController.Linea;
import com.inventario.backend.model.*;
import com.inventario.backend.repository.*;
import java.math.BigDecimal;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/** Proyecta cierres anteriores sin cambiar sus filas ni sus revisiones originales. */
@Component @RequiredArgsConstructor
public class HistorialCajaLocal implements CommandLineRunner {
    private final CierreCajaRepository anteriores;
    private final RegistroCajaRepository registros;
    private final RevisionCierreRepository revisiones;
    private final CambioCajaRepository cambios;
    private final ObjectMapper json;

    @Transactional public void run(String... args) {
        for(var original:anteriores.findAll()){
            if(registros.existsByFechaLegada(original.getFecha())) continue;
            var r=convertir(original,original.getContenido());
            r.setFechaLegada(original.getFecha()); registros.saveAndFlush(r);
            for(var rev:revisiones.findByFechaOrderByIdDesc(original.getFecha())){
                var c=new CambioCaja();c.setRegistroId(r.getId());c.setUsuario(rev.getUsuario());
                c.setMomento(rev.getMomento());c.setMotivo(rev.getMotivo());
                var previo=convertir(original,rev.getAnterior());previo.setId(r.getId());
                c.setAnterior(json.writeValueAsString(previo));cambios.save(c);
            }
        }
    }
    record Anterior(String venta,String base,String baseManana,List<String> conteo,List<Linea> extras,
        List<Linea> gastos,List<Linea> electronicos,String entrega,String recibe,String observacion,String propinas){}
    private BigDecimal valor(String s){return s==null||s.isBlank()?null:new BigDecimal(s);}
    private BigDecimal sumar(BigDecimal a,BigDecimal b){return Objects.requireNonNullElse(a,BigDecimal.ZERO).add(Objects.requireNonNullElse(b,BigDecimal.ZERO));}
    private RegistroCaja convertir(CierreCaja original,String contenido){
        var a=json.readValue(contenido,Anterior.class);
        var efectivo=new ArrayList<>(a.conteo().stream().map(this::valor).toList());
        if(efectivo.size()==11){
            efectivo.set(0,sumar(efectivo.get(0),efectivo.remove(1)));
            efectivo.set(8,sumar(efectivo.get(8),efectivo.remove(9)));
        }
        var f=new Formulario(valor(a.base()),valor(a.baseManana()),valor(a.venta()),"Importe registrado en el cierre histórico",
            efectivo,Objects.requireNonNullElse(a.extras(),List.of()),Objects.requireNonNullElse(a.gastos(),List.of()),
            Objects.requireNonNullElse(a.electronicos(),List.of()),null,null,a.observacion());
        var r=new RegistroCaja();r.setFecha(original.getFecha());r.setFinalizado(original.getActualizado());r.setUsuario(original.getUsuario());
        r.setContenido(json.writeValueAsString(f));r.setDocumentos("[]");r.setDocumentosDia("[]");
        r.setConfirmacion(json.writeValueAsString(Map.of("entrega",Objects.toString(a.entrega(),""),"recibe",Objects.toString(a.recibe(),""),
            "metodo","Histórica","justificacion","Responsables del registro original")));return r;
    }
}
