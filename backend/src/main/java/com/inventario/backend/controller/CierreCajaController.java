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
 @GetMapping("/{fecha}/revisiones") public List<RevisionCierre> historial(@PathVariable LocalDate fecha){return revisiones.findByFechaOrderByIdDesc(fecha);}
}
