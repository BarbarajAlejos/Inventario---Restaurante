package com.inventario.backend.controller;

import com.inventario.backend.model.*;
import com.inventario.backend.repository.*;
import jakarta.servlet.http.HttpSession;
import jakarta.persistence.EntityManager;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.ObjectMapper;
import java.util.*;
import java.time.*;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;

@RestController @RequestMapping("/api/caja") @RequiredArgsConstructor
public class RegistrosCajaController {
    private final RegistroCajaRepository registros;
    private final DocumentoRepository documentos;
    private final VentaDetalleRepository detalles;
    private final AsignacionCajaRepository asignaciones;
    private final ResponsableCajaRepository responsables;
    private final CambioCajaRepository cambios;
    private final CierreCajaRepository anteriores;
    private final ObjectMapper json;
    private final EntityManager em;

    public record Linea(String concepto,BigDecimal valor){}
    public record Formulario(BigDecimal base,BigDecimal siguiente,BigDecimal manual,String justificacionVenta,
        List<BigDecimal> conteo,List<Linea> adicionales,List<Linea> gastos,List<Linea> electronicos,
        Long entrega,Long recibe,String observacion,Boolean cuadreV2){
        public Formulario(BigDecimal base,BigDecimal siguiente,BigDecimal manual,String justificacionVenta,List<BigDecimal> conteo,List<Linea> adicionales,List<Linea> gastos,List<Linea> electronicos,Long entrega,Long recibe,String observacion){
            this(base,siguiente,manual,justificacionVenta,conteo,adicionales,gastos,electronicos,entrega,recibe,observacion,null);
        }
    }
    public record Guardado(Long version,Formulario formulario){}
    public record Firma(Long version,Formulario formulario,String pinEntrega,String pinRecibe,String manual,String motivo,List<Long> documentos,String manualEntrega,String manualRecibe){}
    public record Pdf(Long id,String nombre,String turno,BigDecimal total){}
    private String usuario(HttpSession s){return (String)s.getAttribute("usuario");}
    private List<Pdf> dia(LocalDate fecha){
        return documentos.findByFecha(fecha).stream().sorted(Comparator.comparing(Documento::getId))
            .map(d->new Pdf(d.getId(),d.getNombreArchivo(),d.getTurno(),d.getTotalVenta())).toList();
    }
    @GetMapping("/dia/{fecha}") public Map<String,Object> dia(@PathVariable LocalDate fecha,HttpSession s){
        var out=new LinkedHashMap<String,Object>(); var docs=dia(fecha);
        out.put("fechasBorrador",registros.findByBorradorUsuarioOrderByFechaDesc(usuario(s)).stream().map(RegistroCaja::getFecha).toList());
        out.put("documentos",docs); out.put("periodo",disponibles(fecha,docs));
        out.put("borrador",registros.findByFechaAndBorradorUsuario(fecha,usuario(s)).orElse(null));
        var previo=registros.findFirstByFechaAndFinalizadoIsNotNullOrderByFinalizadoDesc(fecha.minusDays(1));
        var mismoDia=registros.findFirstByFechaAndFinalizadoIsNotNullOrderByFinalizadoDesc(fecha).isPresent();
        out.put("base",mismoDia?null:previo.map(r->json.readValue(r.getContenido(),Formulario.class).siguiente()).orElse(null));
        out.put("manualDia",manualDia(fecha,null,null));out.put("posterior",mismoDia);out.put("historico",anteriores.existsById(fecha)); return out;
    }
    private BigDecimal manualDia(LocalDate fecha,Long salvo,BigDecimal actual){
        BigDecimal total=actual;
        for(var r:registros.findByFechaAndFinalizadoIsNotNull(fecha)){
            if(Objects.equals(r.getId(),salvo) || r.getFechaLegada()!=null) continue;
            var venta=ajuste(json.readValue(r.getContenido(),Formulario.class),Arrays.asList(json.readValue(r.getDocumentos(),Pdf[].class)));
            if(venta!=null) total=total==null?venta:total.add(venta);
        }
        return total;
    }
    private BigDecimal ajuste(Formulario f,List<Pdf> docs){
        if(f.manual()==null)return null;
        if(!Boolean.TRUE.equals(f.cuadreV2()))return f.manual();
        return f.manual().subtract(docs.stream().map(Pdf::total).filter(Objects::nonNull).reduce(BigDecimal.ZERO,BigDecimal::add));
    }
    private List<Pdf> disponibles(LocalDate fecha,List<Pdf> docs){
        // El formato histórico no identifica los documentos utilizados.
        var anterior=anteriores.findById(fecha);
        if(anterior.isPresent()) {
            var nuevos=documentos.findByFecha(fecha).stream().filter(d->d.getFechaCarga().isAfter(anterior.get().getActualizado()))
                .map(Documento::getId).collect(java.util.stream.Collectors.toSet());
            docs=docs.stream().filter(d->nuevos.contains(d.id())).toList();
        }
        return docs.stream().filter(d->!asignaciones.existsById(d.id())).toList();
    }
    @GetMapping("/documentos/{id}") @Transactional(readOnly=true)
    public List<Map<String,Object>> detalle(@PathVariable Long id){
        return detalles.findByDocumentoId(id).stream().map(v->Map.<String,Object>of("producto",v.getProductoVendible().getNombre(),"cantidad",v.getCantidadVendida())).toList();
    }
    @GetMapping public List<RegistroCaja> historial(){return registros.findByFinalizadoIsNotNullOrderByFechaDescFinalizadoDesc();}
    @GetMapping("/{id}/revisiones") public List<CambioCaja> historial(@PathVariable Long id){return cambios.findByRegistroIdOrderByIdDesc(id);}
    private void version(Long actual,Long solicitada){
        if(!Objects.equals(actual,solicitada)) throw new ResponseStatusException(HttpStatus.CONFLICT,"El registro cambió. Recarga el formulario.");
    }
    private RegistroCaja borrador(LocalDate fecha,HttpSession s,Long version){
        var r=registros.findByFechaAndBorradorUsuario(fecha,usuario(s)).orElseGet(RegistroCaja::new);
        version(r.getVersion(),version);r.setFecha(fecha);r.setUsuario(usuario(s));r.setBorradorUsuario(usuario(s));return r;
    }
    @PutMapping("/dia/{fecha}") @Transactional
    public RegistroCaja guardar(@PathVariable LocalDate fecha,@RequestBody Guardado g,HttpSession s){
        var r=borrador(fecha,s,g.version());r.setContenido(json.writeValueAsString(g.formulario()));return registros.saveAndFlush(r);
    }
    @DeleteMapping("/dia/{fecha}") @Transactional
    public Map<String,Boolean> descartar(@PathVariable LocalDate fecha,@RequestParam Long version,HttpSession s){
        var r=borrador(fecha,s,version); registros.delete(r);return Map.of("descartado",true);
    }
    private static boolean vacio(String s){return s==null||s.isBlank();}
    private static void importe(BigDecimal n){
        if(n!=null && (n.signum()<0 || n.stripTrailingZeros().scale()>0 || n.precision()>14))
            throw new IllegalArgumentException("Revisa los importes en pesos.");
    }
    private void validar(Formulario f,List<Pdf> docs){
        if(f==null || f.conteo()==null || f.conteo().size()!=9) throw new IllegalArgumentException("Revisa el conteo.");
        f.conteo().forEach(RegistrosCajaController::importe);importe(f.base());importe(f.siguiente());importe(f.manual());
        for(var lista:Arrays.asList(f.adicionales(),f.gastos(),f.electronicos())){
            if(lista==null)throw new IllegalArgumentException("Falta la lista de conceptos.");
            for(var l:lista){if(l==null || vacio(l.concepto()) || l.valor()==null)throw new IllegalArgumentException("Completa el concepto y el valor.");importe(l.valor());}
        }
        if(Boolean.TRUE.equals(f.cuadreV2())) return;
        var venta=docs.isEmpty()?f.manual():docs.stream().anyMatch(d->d.total()==null)?null:
            docs.stream().map(Pdf::total).reduce(BigDecimal.ZERO,BigDecimal::add);
        var pagos=f.electronicos().stream().map(Linea::valor).reduce(BigDecimal.ZERO,BigDecimal::add);
        if(venta!=null && pagos.compareTo(venta)>0)throw new IllegalArgumentException("Los pagos electrónicos superan la venta del periodo.");
        if(f.manual()!=null && (!docs.isEmpty() || vacio(f.justificacionVenta())))
            throw new IllegalArgumentException("La venta manual requiere un periodo sin PDF y una justificación.");
    }
    private ResponsableCaja persona(Long id){
        if(id==null)throw new IllegalArgumentException("Selecciona ambos responsables.");
        return responsables.findById(id).filter(ResponsableCaja::isActivo).orElseThrow(()->new IllegalArgumentException("Responsable inactivo o desconocido."));
    }
    public record ConsultaPin(Long responsable,String pin){}
    @PostMapping("/verificar-pin")
    public Map<String,Boolean> verificarPin(@RequestBody ConsultaPin consulta){
        var responsable=persona(consulta.responsable());
        return Map.of("verificado",ResponsablesCajaController.coincide(consulta.pin(),responsable.getPinHash()));
    }
    private String metodo(ResponsableCaja persona,String pin,String motivo,String rol){
        if(!vacio(motivo)) return "Manual";
        if(ResponsablesCajaController.coincide(pin,persona.getPinHash())) return "PIN";
        throw new IllegalArgumentException(rol+": no se verificó con PIN. Reintenta o justifica la confirmación sin PIN.");
    }
    private String confirmar(Firma f){
        var entrega=persona(f.formulario().entrega());
        var recibe=persona(f.formulario().recibe());
        // Los clientes anteriores envían una justificación conjunta.
        String motivoEntrega=Objects.toString(f.manualEntrega(),Objects.toString(f.manual(),"")).trim();
        String motivoRecibe=Objects.toString(f.manualRecibe(),Objects.toString(f.manual(),"")).trim();
        String entregaPor=metodo(entrega,f.pinEntrega(),motivoEntrega,"Entrega");
        String recibePor=metodo(recibe,f.pinRecibe(),motivoRecibe,"Recibe");
        return json.writeValueAsString(Map.of("entrega",entrega.getNombre(),"recibe",recibe.getNombre(),
            "metodo",entregaPor.equals(recibePor)?entregaPor:"Mixta","metodoEntrega",entregaPor,"metodoRecibe",recibePor,
            "justificacionEntrega",motivoEntrega,"justificacionRecibe",motivoRecibe));
    }
    @PostMapping("/dia/{fecha}/finalizar") @Transactional
    public RegistroCaja finalizar(@PathVariable LocalDate fecha,@RequestBody Firma f,HttpSession s){
        var r=borrador(fecha,s,f.version()); var dia=dia(fecha);var periodo=disponibles(fecha,dia);
        if(!Objects.equals(f.documentos(),periodo.stream().map(Pdf::id).toList()))throw new ResponseStatusException(HttpStatus.CONFLICT,"Las ventas cambiaron. Revisa el periodo.");
        validar(f.formulario(),periodo);r.setConfirmacion(confirmar(f));r.setBorradorUsuario(null);
        r.setDocumentosDia(json.writeValueAsString(dia));r.setDocumentos(json.writeValueAsString(periodo));
        r.setVentaManualDia(manualDia(fecha,r.getId(),ajuste(f.formulario(),periodo)));
        r.setFinalizado(LocalDateTime.now());r.setContenido(json.writeValueAsString(f.formulario()));registros.saveAndFlush(r);
        for(var d:periodo){var a=new AsignacionCaja();a.setDocumentoId(d.id());a.setRegistroId(r.getId());em.persist(a);}
        em.flush();return r;
    }
    @PutMapping("/{id}/revision") @Transactional
    public RegistroCaja editar(@PathVariable Long id,@RequestBody Firma f,HttpSession s){
        var r=registros.findById(id).filter(x->x.getFinalizado()!=null).orElseThrow();
        version(r.getVersion(),f.version());if(vacio(f.motivo()))throw new IllegalArgumentException("Escribe el motivo de la revisión.");
        var actuales=dia(r.getFecha());
        var libres=disponibles(r.getFecha(),actuales).stream().map(Pdf::id).toList();
        var periodo=actuales.stream().filter(d->asignaciones.findById(d.id()).map(a->id.equals(a.getRegistroId()))
            .orElse(libres.contains(d.id()) && f.documentos()!=null && f.documentos().contains(d.id()))).toList();
        if(!Objects.equals(f.documentos(),periodo.stream().map(Pdf::id).toList()))throw new IllegalArgumentException("Recarga el detalle de ventas.");
        validar(f.formulario(),periodo);String firma=confirmar(f);
        var cambio=new CambioCaja();cambio.setRegistroId(id);cambio.setMomento(LocalDateTime.now());cambio.setUsuario(usuario(s));
        cambio.setMotivo(f.motivo());cambio.setAnterior(json.writeValueAsString(r));cambios.save(cambio);
        for(var d:periodo) if(libres.contains(d.id())){
            var a=new AsignacionCaja();a.setDocumentoId(d.id());a.setRegistroId(id);em.persist(a);
        }
        r.setVentaManualDia(manualDia(r.getFecha(),id,ajuste(f.formulario(),periodo)));
        r.setUsuario(usuario(s));r.setContenido(json.writeValueAsString(f.formulario()));r.setConfirmacion(firma);
        r.setDocumentos(json.writeValueAsString(periodo));r.setDocumentosDia(json.writeValueAsString(actuales));return registros.saveAndFlush(r);
    }
}
