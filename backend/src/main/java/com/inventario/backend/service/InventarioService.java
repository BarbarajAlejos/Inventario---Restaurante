package com.inventario.backend.service;

import com.inventario.backend.dto.Dtos.ManualRequest;
import com.inventario.backend.dto.Dtos.Rango;
import com.inventario.backend.dto.Dtos.AjusteHistorialDto;
import com.inventario.backend.model.Ajuste;
import com.inventario.backend.model.Documento;
import com.inventario.backend.model.InventarioDiario;
import com.inventario.backend.model.Producto;
import com.inventario.backend.model.RecetaDetalle;
import com.inventario.backend.model.VentaDetalle;
import com.inventario.backend.repository.AjusteRepository;
import com.inventario.backend.repository.DocumentoRepository;
import com.inventario.backend.repository.InventarioDiarioRepository;
import com.inventario.backend.repository.ProductoRepository;
import com.inventario.backend.repository.RecetaDetalleRepository;
import com.inventario.backend.repository.VentaDetalleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Cálculo de la hoja de inventario:
 * TOTAL = VIENE + ENTRA - SALE (ventas) - SALE (manual) + AJUSTE
 * Todo es idempotente: recalcular un día cuantas veces se quiera no duplica filas
 * y conserva lo que se digitó a mano (entradas, salidas manuales, ajustes).
 */
@Service
public class InventarioService {

    private final DocumentoRepository documentos;
    private final VentaDetalleRepository ventas;
    private final RecetaDetalleRepository recetas;
    private final ProductoRepository productos;
    private final InventarioDiarioRepository inventario;
    private final AjusteRepository ajustes;

    public InventarioService(DocumentoRepository documentos, VentaDetalleRepository ventas,
                             RecetaDetalleRepository recetas, ProductoRepository productos,
                             InventarioDiarioRepository inventario, AjusteRepository ajustes) {
        this.documentos = documentos;
        this.ventas = ventas;
        this.recetas = recetas;
        this.productos = productos;
        this.inventario = inventario;
        this.ajustes = ajustes;
    }

    // ------------------------------------------------------------------ lectura

    @Transactional(readOnly = true)
    public List<InventarioDiario> listar(LocalDate desde, LocalDate hasta) {
        List<InventarioDiario> filas = inventario.findByFechaBetweenOrderByFechaAsc(desde, hasta);
        filas.removeIf(i -> !i.getProducto().visibleEn(i.getFecha()));
        filas.forEach(this::adjuntarComentario);
        return filas;
    }

    private void adjuntarComentario(InventarioDiario fila) {
        ajustes.findTopByInventarioDiarioIdAndTipoOrderByFechaAjusteDesc(fila.getId(), "CONTEO_REAL")
                .map(Ajuste::getMotivo).ifPresent(fila::setComentarioAjuste);
        ajustes.findTopByInventarioDiarioIdAndTipoOrderByFechaAjusteDesc(fila.getId(), "VIENE_MANUAL")
                .map(Ajuste::getMotivo).ifPresent(fila::setComentarioViene);
    }

    /** Productos que quedaron por debajo del mínimo en la fecha dada (o en el último día con datos). */
    @Transactional(readOnly = true)
    public List<InventarioDiario> alertas(LocalDate fecha) {
        LocalDate f = fecha != null ? fecha : inventario.ultimaFecha().orElse(null);
        if (f == null) {
            return List.of();
        }
        return inventario.findByFecha(f).stream()
                .filter(i -> i.getProducto().visibleEn(f))
                .filter(i -> i.getStockFinal().compareTo((i.getProducto().getStockMinimo() == null ? BigDecimal.ZERO : i.getProducto().getStockMinimo())) < 0)
                .sorted(Comparator.comparing((InventarioDiario i) -> i.getProducto().getNombre()))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Rango rango() {
        return new Rango(inventario.primeraFecha().orElse(null), inventario.ultimaFecha().orElse(null));
    }

    @Transactional(readOnly = true)
    public List<AjusteHistorialDto> historialProducto(Long productoId) {
        return ajustes.historialPorProducto(productoId).stream().map(a -> {
            BigDecimal anterior = a.getCantidadCalculada();
            BigDecimal nueva = a.getCantidadReal();
            return new AjusteHistorialDto(
                    a.getId(),
                    a.getInventarioDiario().getFecha(),
                    a.getFechaAjuste(),
                    a.getTipo() == null ? "CONTEO_REAL" : a.getTipo(),
                    anterior,
                    nueva,
                    nueva.subtract(anterior),
                    a.getMotivo(),
                    a.getUsuario() == null ? "Registro anterior" : a.getUsuario()
            );
        }).toList();
    }

    // ------------------------------------------------------------------ cálculo

    /** Crea o actualiza la fila de TODOS los productos para un día. */
    @Transactional
    public List<InventarioDiario> recalcularDia(LocalDate fecha) {
        Map<Long, List<RecetaDetalle>> recetasPorVendible = recetas.findAll().stream()
                .collect(Collectors.groupingBy(r -> r.getProductoVendible().getId()));
        Map<Long, BigDecimal> consumo = consumoDelDia(fecha, recetasPorVendible);

        Map<Long, InventarioDiario> existentes = new HashMap<>();
        for (InventarioDiario i : inventario.findByFecha(fecha)) {
            existentes.putIfAbsent(i.getProducto().getId(), i);
        }

        List<InventarioDiario> resultado = new ArrayList<>();
        for (Producto p : productos.findAll()) {
            InventarioDiario fila = existentes.get(p.getId());
            if (!p.visibleEn(fecha)) continue;
            if (fila == null) {
                fila = new InventarioDiario();
                fila.setFecha(fecha);
                fila.setProducto(p);
            }
            BigDecimal inicial = fila.isVieneEditado() ? fila.getStockInicial() : stockInicialPara(fecha, p);
            fila.setStockInicial(inicial);
            fila.setSalidas(consumo.getOrDefault(p.getId(), BigDecimal.ZERO));
            fila.setStockFinal(inicial.add(fila.getEntradas()).subtract(fila.getSalidas())
                    .subtract(fila.getSalidasManuales()).add(fila.getAjuste()));
            resultado.add(fila);
        }
        return inventario.saveAll(resultado);
    }

    /** Recalcula las fechas con datos (inventario o PDFs) desde la dada en adelante, en orden. */
    @Transactional
    public void recalcularDesde(LocalDate fecha) {
        TreeSet<LocalDate> fechas = new TreeSet<>(inventario.fechasDesde(fecha));
        fechas.addAll(documentos.fechasDesde(fecha));
        for (LocalDate f : fechas) {
            recalcularDia(f);
        }
    }

    /** Calcula todos los días de un rango (aunque no tengan ventas) y propaga a los posteriores. */
    @Transactional
    public int recalcularRango(LocalDate desde, LocalDate hasta) {
        LocalDate fin = hasta != null ? hasta : desde;
        if (fin.isBefore(desde)) {
            throw new IllegalArgumentException("La fecha final no puede ser anterior a la inicial.");
        }
        if (ChronoUnit.DAYS.between(desde, fin) > 62) {
            throw new IllegalArgumentException("El rango máximo es de 62 días.");
        }
        // Materializa el domingo anterior para que el Viene del lunes sea exactamente su saldo final.
        recalcularDia(desde.minusDays(1));
        int filas = 0;
        for (LocalDate f = desde; !f.isAfter(fin); f = f.plusDays(1)) {
            filas += recalcularDia(f).size();
        }
        recalcularDesde(fin.plusDays(1));
        return filas;
    }

    /** Se usa cuando cambian recetas o el stock inicial de un producto. */
    @Transactional
    public void recalcularTodo() {
        LocalDate a = inventario.primeraFecha().orElse(null);
        LocalDate b = documentos.primeraFecha().orElse(null);
        LocalDate desde = a == null ? b : (b == null ? a : (a.isBefore(b) ? a : b));
        if (desde != null) {
            recalcularDesde(desde);
        }
    }

    // ------------------------------------------------------------------ captura manual

    /**
     * Registra lo que se digita a mano para un producto en un día:
     * entradas (compras), salidas manuales (p. ej. botellas abiertas) y/o conteo real.
     */
    @Transactional
    public InventarioDiario registrarManual(ManualRequest r, String usuario) {
        if (r.fecha() == null || r.productoId() == null) {
            throw new IllegalArgumentException("Falta la fecha o el producto.");
        }
        if ((r.entradas() != null && r.entradas().compareTo(BigDecimal.ZERO) < 0)
                || (r.salidasManuales() != null && r.salidasManuales().compareTo(BigDecimal.ZERO) < 0)
                || (r.conteoReal() != null && r.conteoReal().compareTo(BigDecimal.ZERO) < 0)
                || (r.viene() != null && r.viene().compareTo(BigDecimal.ZERO) < 0)) {
            throw new IllegalArgumentException("Entradas y salidas deben ser cero o positivas.");
        }

        if (!productos.findById(r.productoId()).orElseThrow().visibleEn(r.fecha())) throw new IllegalArgumentException("Producto inactivo para esta fecha.");
        recalcularDia(r.fecha()); // garantiza que existan las filas del día
        InventarioDiario fila = buscarFila(r.fecha(), r.productoId());

        BigDecimal vieneAnterior = fila.getStockInicial();
        if (r.viene() != null) {
            fila.setStockInicial(r.viene());
            fila.setVieneEditado(true);
        }
        boolean cambioViene = r.viene() != null && vieneAnterior.compareTo(fila.getStockInicial()) != 0;
        if (r.entradas() != null) {
            fila.setEntradas(r.entradas());
        }
        BigDecimal salidasManualesAnteriores = fila.getSalidasManuales();

        if (r.salidasManuales() != null) {
            fila.setSalidasManuales(r.salidasManuales());
        }

        BigDecimal base = fila.getStockInicial().add(fila.getEntradas()).subtract(fila.getSalidas()).subtract(fila.getSalidasManuales());
        BigDecimal nuevoAjuste = fila.getAjuste();
        BigDecimal conteo = null;
        if (r.conteoReal() != null) {
            conteo = r.conteoReal();
            nuevoAjuste = conteo.subtract(base);
        }

        boolean cambioSale = salidasManualesAnteriores.compareTo(fila.getSalidasManuales()) != 0;
        boolean cambioQueda = r.conteoReal() != null && nuevoAjuste.compareTo(fila.getAjuste()) != 0;
        if (cambioViene) {
            Ajuste log = new Ajuste();
            log.setInventarioDiario(fila);
            log.setCantidadCalculada(vieneAnterior);
            log.setCantidadReal(fila.getStockInicial());
            log.setTipo("VIENE_MANUAL");
            log.setUsuario(usuario);
            log.setMotivo(r.motivo() == null || r.motivo().isBlank() ? null : r.motivo().trim());
            log.setFechaAjuste(LocalDateTime.now());
            ajustes.save(log);
        }

        if (cambioSale) {
            Ajuste log = new Ajuste();
            log.setInventarioDiario(fila);
            log.setCantidadCalculada(salidasManualesAnteriores);
            log.setCantidadReal(fila.getSalidasManuales());
            log.setTipo("SALIDA_MANUAL");
            log.setUsuario(usuario);
            log.setMotivo(r.motivo() == null || r.motivo().isBlank() ? null : r.motivo().trim());
            log.setFechaAjuste(LocalDateTime.now());
            ajustes.save(log);
        }

        if (cambioQueda) {
            Ajuste log = new Ajuste();
            log.setInventarioDiario(fila);
            log.setCantidadCalculada(base);
            log.setCantidadReal(conteo);
            log.setTipo("CONTEO_REAL");
            log.setUsuario(usuario);
            log.setMotivo(r.motivo() == null || r.motivo().isBlank() ? null : r.motivo().trim());
            log.setFechaAjuste(LocalDateTime.now());
            ajustes.save(log);
        }
        fila.setAjuste(nuevoAjuste);
        fila.setStockFinal(base.add(fila.getAjuste()));
        inventario.save(fila);

        recalcularDesde(r.fecha()); // propaga el nuevo "viene" a los días siguientes
        return buscarFila(r.fecha(), r.productoId());
    }

    @org.springframework.beans.factory.annotation.Autowired
    private com.inventario.backend.repository.LimpiezaInventarioRepository limpiezas;

    public record LimpiezaRequest(LocalDate fecha, List<Long> productos, List<String> campos) {}
    private void validarLimpieza(LocalDate fecha) {
        LocalDate lunes = LocalDate.now(java.time.ZoneId.of("America/Bogota")).with(java.time.DayOfWeek.MONDAY);
        if (fecha == null || fecha.isBefore(lunes) || fecha.isAfter(lunes.plusDays(6)))
            throw new IllegalArgumentException("Solo se puede limpiar la semana actual.");
        if (!documentos.fechasDesde(fecha.plusDays(1)).isEmpty() || inventario.fechasDesde(fecha.plusDays(1)).stream()
            .flatMap(f -> inventario.findByFecha(f).stream()).anyMatch(i -> i.isVieneEditado() || i.getEntradas().signum()!=0 || i.getSalidasManuales().signum()!=0 || i.getAjuste().signum()!=0 || i.getSalidas().signum()!=0 || ajustes.existsByInventarioDiarioId(i.getId())))
            throw new IllegalArgumentException("Existen movimientos posteriores. No se puede limpiar ni deshacer este día.");
    }
    private String cod(String s) { return s == null ? "-" : java.util.Base64.getEncoder().encodeToString(s.getBytes(java.nio.charset.StandardCharsets.UTF_8)); }
    private String dec(String s) { return s.equals("-") ? null : new String(java.util.Base64.getDecoder().decode(s), java.nio.charset.StandardCharsets.UTF_8); }
    private String estado(InventarioDiario i) {
        return String.join("|", i.getProducto().getId().toString(), i.getStockInicial().stripTrailingZeros().toPlainString(), Boolean.toString(i.isVieneEditado()), i.getEntradas().stripTrailingZeros().toPlainString(), i.getSalidasManuales().stripTrailingZeros().toPlainString(), i.getAjuste().stripTrailingZeros().toPlainString(), i.getSalidas().stripTrailingZeros().toPlainString(), i.getStockFinal().stripTrailingZeros().toPlainString(),
            cod(comentario(i,"VIENE_MANUAL")), cod(comentario(i,"CONTEO_REAL")), cod(comentario(i,"SALIDA_MANUAL")), ajustes.findTopByInventarioDiarioIdOrderByIdDesc(i.getId()).map(a->a.getId().toString()).orElse("-"));
    }
    private String comentario(InventarioDiario i,String tipo) { return ajustes.findTopByInventarioDiarioIdAndTipoOrderByFechaAjusteDesc(i.getId(),tipo).map(Ajuste::getMotivo).orElse(null); }
    private void nota(InventarioDiario i,String tipo,String motivo,String usuario) {
        Ajuste a=new Ajuste(); a.setInventarioDiario(i); a.setTipo(tipo); a.setMotivo(motivo); a.setUsuario(usuario); a.setFechaAjuste(LocalDateTime.now());
        BigDecimal valor=tipo.equals("VIENE_MANUAL")?i.getStockInicial():tipo.equals("SALIDA_MANUAL")?i.getSalidasManuales():i.getStockFinal();
        a.setCantidadCalculada(valor); a.setCantidadReal(valor); ajustes.save(a);
    }
    @Transactional
    public synchronized void limpiar(LimpiezaRequest r,String usuario) {
        validarLimpieza(r.fecha());
        if(r.productos()==null || r.productos().isEmpty() || r.campos()==null || r.campos().isEmpty() || !java.util.Set.of("viene","entradas","salidas","ajuste","comentarios").containsAll(r.campos())) throw new IllegalArgumentException("Selecciona productos y campos válidos.");
        List<InventarioDiario> filas=inventario.findByFecha(r.fecha()).stream().filter(i->r.productos().contains(i.getProducto().getId()) && i.getProducto().visibleEn(r.fecha())).sorted(Comparator.comparing(i->i.getProducto().getId())).toList();
        if(filas.isEmpty()) throw new IllegalArgumentException("No hay registros para limpiar. Calcula el día primero.");
        var l=new com.inventario.backend.model.LimpiezaInventario(); l.setFecha(r.fecha()); l.setUsuario(usuario); l.setRespaldo(filas.stream().map(this::estado).collect(Collectors.joining("\n")));
        for(var i:filas) {
            if(r.campos().contains("viene")) i.setVieneEditado(false);
            if(r.campos().contains("entradas")) i.setEntradas(BigDecimal.ZERO);
            if(r.campos().contains("salidas")) i.setSalidasManuales(BigDecimal.ZERO);
            if(r.campos().contains("ajuste")) i.setAjuste(BigDecimal.ZERO);
            if(r.campos().contains("comentarios")) for(String t:List.of("VIENE_MANUAL","CONTEO_REAL","SALIDA_MANUAL")) nota(i,t,null,usuario);
        }
        inventario.flush(); recalcularDesde(r.fecha()); inventario.flush();
        l.setEstadoPosterior(filas.stream().map(this::estado).collect(Collectors.joining("\n"))); limpiezas.save(l);
    }
    @Transactional(readOnly=true)
    public boolean puedeDeshacer(LocalDate fecha) { return limpiezas.findFirstByFechaAndDeshechaFalseOrderByIdDesc(fecha).isPresent(); }
    @Transactional
    public synchronized void deshacer(LocalDate fecha,String usuario) {
        validarLimpieza(fecha);
        var l=limpiezas.findFirstByFechaAndDeshechaFalseOrderByIdDesc(fecha).orElseThrow(()->new IllegalArgumentException("No hay limpieza para deshacer."));
        for(String linea:l.getEstadoPosterior().split("\n")) {
            var i=buscarFila(fecha,Long.valueOf(linea.split("\\|",-1)[0]));
            if(!estado(i).equals(linea) || !i.getProducto().visibleEn(fecha)) throw new IllegalArgumentException("Los registros cambiaron después de limpiar. No se pueden sobrescribir.");
        }
        for(String linea:l.getRespaldo().split("\n")) {
            String[] v=linea.split("\\|",-1); var i=buscarFila(fecha,Long.valueOf(v[0]));
            i.setStockInicial(new BigDecimal(v[1])); i.setVieneEditado(Boolean.parseBoolean(v[2])); i.setEntradas(new BigDecimal(v[3])); i.setSalidasManuales(new BigDecimal(v[4])); i.setAjuste(new BigDecimal(v[5]));
            nota(i,"VIENE_MANUAL",dec(v[8]),usuario); nota(i,"CONTEO_REAL",dec(v[9]),usuario); nota(i,"SALIDA_MANUAL",dec(v[10]),usuario);
        }
        inventario.flush(); recalcularDesde(fecha); l.setDeshecha(true); limpiezas.save(l);
    }

    // ------------------------------------------------------------------ internos

    private InventarioDiario buscarFila(LocalDate fecha, Long productoId) {
        return inventario.findByFecha(fecha).stream()
                .filter(i -> i.getProducto().getId().equals(productoId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado."));
    }

    private Map<Long, BigDecimal> consumoDelDia(LocalDate fecha, Map<Long, List<RecetaDetalle>> recetasPorVendible) {
        Map<Long, BigDecimal> consumo = new HashMap<>();
        for (Documento d : documentos.findByFecha(fecha)) {
            for (VentaDetalle v : ventas.findByDocumentoId(d.getId())) {
                List<RecetaDetalle> receta = recetasPorVendible.getOrDefault(v.getProductoVendible().getId(), List.of());
                for (RecetaDetalle linea : receta) {
                    consumo.merge(linea.getProducto().getId(),
                            linea.getCantidad().multiply(BigDecimal.valueOf(v.getCantidadVendida())), BigDecimal::add);
                }
            }
        }
        return consumo;
    }

    /** El último total conocido antes de esta fecha; si no hay historial, el stock inicial del producto. */
    private BigDecimal stockInicialPara(LocalDate fecha, Producto p) {
        Optional<InventarioDiario> previa =
                inventario.findFirstByProductoIdAndFechaLessThanOrderByFechaDesc(p.getId(), fecha);
        while (previa.isPresent() && !p.visibleEn(previa.get().getFecha())) {
            previa = inventario.findFirstByProductoIdAndFechaLessThanOrderByFechaDesc(p.getId(), previa.get().getFecha());
        }
        if (previa.isPresent()) {
            return previa.get().getStockFinal();
        }
        return p.getStockActual() == null ? BigDecimal.ZERO : p.getStockActual();
    }
}
