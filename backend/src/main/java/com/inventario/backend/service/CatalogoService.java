package com.inventario.backend.service;

import com.inventario.backend.dto.Dtos.AliasDto;
import com.inventario.backend.dto.Dtos.LineaReceta;
import com.inventario.backend.dto.Dtos.LineaRecetaRequest;
import com.inventario.backend.dto.Dtos.RecetaDto;
import com.inventario.backend.model.Producto;
import com.inventario.backend.model.ProductoVendible;
import com.inventario.backend.model.ProductoVendibleAlias;
import com.inventario.backend.model.RecetaDetalle;
import com.inventario.backend.repository.ProductoRepository;
import com.inventario.backend.repository.ProductoVendibleAliasRepository;
import com.inventario.backend.repository.ProductoVendibleRepository;
import com.inventario.backend.repository.RecetaDetalleRepository;
import com.inventario.backend.util.Texto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Productos vendibles (lo que sale en el POS), sus recetas y sus nombres alternos. */
@Service
public class CatalogoService {

    private final ProductoVendibleRepository vendibles;
    private final RecetaDetalleRepository recetas;
    private final ProductoVendibleAliasRepository alias;
    private final ProductoRepository productos;
    private final InventarioService inventario;

    public CatalogoService(ProductoVendibleRepository vendibles, RecetaDetalleRepository recetas,
                           ProductoVendibleAliasRepository alias, ProductoRepository productos,
                           InventarioService inventario) {
        this.vendibles = vendibles;
        this.recetas = recetas;
        this.alias = alias;
        this.productos = productos;
        this.inventario = inventario;
    }

    // ------------------------------------------------------------------ recetas

    @Transactional(readOnly = true)
    public List<RecetaDto> listarRecetas() {
        Map<Long, List<RecetaDetalle>> porVendible = recetas.findAll().stream()
                .collect(Collectors.groupingBy(r -> r.getProductoVendible().getId()));
        List<RecetaDto> resultado = new ArrayList<>();
        for (ProductoVendible v : vendibles.findAll()) {
            resultado.add(aDto(v, porVendible.getOrDefault(v.getId(), List.of())));
        }
        resultado.sort(Comparator.comparing(RecetaDto::nombre));
        return resultado;
    }

    @Transactional
    public RecetaDto crearVendible(String nombre) {
        String limpio = Texto.limpiar(nombre);
        if (limpio.isEmpty()) {
            throw new IllegalArgumentException("El nombre es obligatorio.");
        }
        validarNombreLibre(limpio);
        ProductoVendible v = new ProductoVendible();
        v.setNombre(limpio);
        return aDto(vendibles.save(v), List.of());
    }

    /** Reemplaza todas las líneas de la receta y recalcula el inventario con la receta nueva. */
    @Transactional
    public RecetaDto guardarReceta(Long vendibleId, List<LineaRecetaRequest> lineas) {
        ProductoVendible v = vendibles.findById(vendibleId)
                .orElseThrow(() -> new IllegalArgumentException("Producto vendible no encontrado."));

        Map<Long, BigDecimal> consolidado = new LinkedHashMap<>();
        if (lineas != null) {
            for (LineaRecetaRequest l : lineas) {
                if (l.productoId() == null) {
                    continue;
                }
                if (l.cantidad() == null || l.cantidad().compareTo(BigDecimal.ZERO) <= 0) {
                    throw new IllegalArgumentException("Cada ingrediente debe tener una cantidad mayor a cero.");
                }
                consolidado.merge(l.productoId(), l.cantidad(), BigDecimal::add);
            }
        }

        recetas.deleteByProductoVendibleId(vendibleId);
        recetas.flush();

        List<RecetaDetalle> nuevas = new ArrayList<>();
        for (Map.Entry<Long, BigDecimal> e : consolidado.entrySet()) {
            Producto p = productos.findById(e.getKey())
                    .orElseThrow(() -> new IllegalArgumentException("Un ingrediente de la receta ya no existe."));
            RecetaDetalle r = new RecetaDetalle();
            r.setProductoVendible(v);
            r.setProducto(p);
            r.setCantidad(e.getValue());
            nuevas.add(r);
        }
        recetas.saveAll(nuevas);
        inventario.recalcularTodo();
        return aDto(v, nuevas);
    }

    @Transactional
    public void eliminarVendible(Long id) {
        recetas.deleteByProductoVendibleId(id);
        alias.deleteByProductoVendibleId(id);
        vendibles.deleteById(id);
        vendibles.flush(); // si tiene ventas registradas falla con un 409 claro
    }

    // ------------------------------------------------------------------ alias

    @Transactional(readOnly = true)
    public List<AliasDto> listarAlias() {
        List<AliasDto> lista = new ArrayList<>();
        for (ProductoVendibleAlias a : alias.findAll()) {
            lista.add(new AliasDto(a.getId(), a.getNombreComoApareceEnPdf(),
                    a.getProductoVendible().getId(), a.getProductoVendible().getNombre()));
        }
        lista.sort(Comparator.comparing(AliasDto::alias));
        return lista;
    }

    @Transactional
    public AliasDto crearAlias(String nombreAlias, Long vendibleId) {
        String limpio = Texto.limpiar(nombreAlias);
        if (limpio.isEmpty()) {
            throw new IllegalArgumentException("Escribe el nombre tal como sale en el POS.");
        }
        ProductoVendible v = vendibles.findById(vendibleId)
                .orElseThrow(() -> new IllegalArgumentException("Producto vendible no encontrado."));
        validarNombreLibre(limpio);
        ProductoVendibleAlias a = new ProductoVendibleAlias();
        a.setNombreComoApareceEnPdf(limpio);
        a.setProductoVendible(v);
        ProductoVendibleAlias guardado = alias.save(a);
        return new AliasDto(guardado.getId(), guardado.getNombreComoApareceEnPdf(), v.getId(), v.getNombre());
    }

    @Transactional
    public void eliminarAlias(Long id) {
        alias.deleteById(id);
    }

    // ------------------------------------------------------------------ internos

    private void validarNombreLibre(String nombre) {
        String clave = Texto.clave(nombre);
        boolean enVendibles = vendibles.findAll().stream().anyMatch(v -> Texto.clave(v.getNombre()).equals(clave));
        boolean enAlias = alias.findAll().stream()
                .anyMatch(a -> Texto.clave(a.getNombreComoApareceEnPdf()).equals(clave));
        if (enVendibles || enAlias) {
            throw new IllegalArgumentException("Ese nombre ya existe como producto vendible o como nombre alterno.");
        }
    }

    private RecetaDto aDto(ProductoVendible v, List<RecetaDetalle> lineas) {
        List<LineaReceta> dtoLineas = lineas.stream()
                .map(l -> new LineaReceta(l.getProducto().getId(), l.getProducto().getNombre(), l.getCantidad()))
                .sorted(Comparator.comparing(LineaReceta::productoNombre))
                .collect(Collectors.toList());
        return new RecetaDto(v.getId(), v.getNombre(), dtoLineas);
    }
}
