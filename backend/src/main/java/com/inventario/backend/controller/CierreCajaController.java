package com.inventario.backend.controller;
import com.inventario.backend.model.*;
import com.inventario.backend.repository.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;
@RestController @RequestMapping("/api/cierres")
public class CierreCajaController {
 private final CierreCajaRepository cierres;
 private final RevisionCierreRepository revisiones;
 private final DocumentoRepository documentos;
 public CierreCajaController(CierreCajaRepository c,RevisionCierreRepository r,DocumentoRepository d){cierres=c;revisiones=r;documentos=d;}
 @GetMapping public List<CierreCaja> lista(){return cierres.findAllByOrderByFechaDesc();}
 @GetMapping("/{fecha}") public Map<String,Object> consultar(@PathVariable LocalDate fecha){
  var docs=documentos.findByFecha(fecha); var out=new LinkedHashMap<String,Object>();
  out.put("totalPos",docs.stream().map(Documento::getTotalVenta).filter(Objects::nonNull).reduce(BigDecimal.ZERO,BigDecimal::add));
  out.put("documentos",docs.size()); out.put("sinTotal",docs.stream().filter(d->d.getTotalVenta()==null).count());
  out.put("cierre",cierres.findById(fecha).orElse(null)); return out;
 }
 public record Solicitud(String contenido,String motivo,Long version){}
 @PutMapping("/{fecha}") @Transactional public CierreCaja guardar(@PathVariable LocalDate fecha,@RequestBody Solicitud req,HttpSession sesion){
  if(req.contenido()==null || req.contenido().length()>30000) throw new IllegalArgumentException("Contenido inválido.");
  var existente=cierres.findById(fecha); var c=existente.orElseGet(CierreCaja::new);
  String usuario=String.valueOf(sesion.getAttribute("usuario"));
  if(existente.isPresent()){
   if(!Objects.equals(c.getVersion(),req.version())) throw new IllegalArgumentException("El cierre cambió. Recarga antes de editar.");
   if(req.motivo()==null || req.motivo().isBlank() || req.motivo().length()>2000) throw new IllegalArgumentException("Indica el motivo de edición.");
   var r=new RevisionCierre();r.setFecha(fecha);r.setMomento(LocalDateTime.now());r.setUsuario(usuario);r.setMotivo(req.motivo());r.setAnterior(c.getContenido());revisiones.save(r);
  } else if(req.version()!=null) throw new IllegalArgumentException("Recarga el cierre.");
  c.setFecha(fecha);c.setContenido(req.contenido());c.setUsuario(usuario);c.setActualizado(LocalDateTime.now());return cierres.saveAndFlush(c);
 }
 @GetMapping("/{fecha}/revisiones") public List<RevisionCierre> historial(@PathVariable LocalDate fecha){return revisiones.findByFechaOrderByIdDesc(fecha);}
}
