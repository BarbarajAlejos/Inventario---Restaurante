package com.inventario.backend.config;

import com.inventario.backend.model.Producto;
import com.inventario.backend.model.ProductoVendible;
import com.inventario.backend.model.ProductoVendibleAlias;
import com.inventario.backend.model.RecetaDetalle;
import com.inventario.backend.repository.ProductoRepository;
import com.inventario.backend.repository.ProductoVendibleAliasRepository;
import com.inventario.backend.repository.ProductoVendibleRepository;
import com.inventario.backend.repository.RecetaDetalleRepository;
import com.inventario.backend.util.Texto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * Carga el catálogo real del restaurante al arrancar: insumos, productos vendibles (nombres del POS),
 * alias de typos conocidos y recetas. Es idempotente: solo crea lo que falta.
 * Las recetas solo se siembran si la tabla receta_detalle está vacía, para no pisar tus ediciones.
 * Para desactivarlo: app.seed.enabled=false en application.properties.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private static final String CARNES = "Carnes y proteínas";
    private static final String BEBIDAS = "Bebidas y licores";

    /** Insumos que se controlan (hoja de inventario del negocio). {categoría, nombre} */
    private static final String[][] PRODUCTOS = {
            {CARNES, "Pechuga"}, {CARNES, "Trucha"}, {CARNES, "Bagre"}, {CARNES, "Churrasco"},
            {CARNES, "Punta"}, {CARNES, "Lomo Res"}, {CARNES, "Lomo Cerdo"}, {CARNES, "Centro"},
            {CARNES, "Sobrebarriga"}, {CARNES, "Costilla Cerdo"}, {CARNES, "Lengua"}, {CARNES, "Chuleta"},
            {CARNES, "Chicharron"}, {CARNES, "X Chicharron"}, {CARNES, "Chorizos"}, {CARNES, "Aguacates"},
            {CARNES, "Huevos"},
            {BEBIDAS, "Gaseosa"}, {BEBIDAS, "Agua"}, {BEBIDAS, "Club Colombia"}, {BEBIDAS, "Heineken"},
            {BEBIDAS, "Poker"}, {BEBIDAS, "Aguila"}, {BEBIDAS, "Corona"}, {BEBIDAS, "Cola y Pola"},
            {BEBIDAS, "Te"}, {BEBIDAS, "Jugos"}, {BEBIDAS, "Limonada Coco"}, {BEBIDAS, "Postres"},
            {BEBIDAS, "Guaro 1/2"}, {BEBIDAS, "Guaro Botella"}, {BEBIDAS, "Ron 1/2"}, {BEBIDAS, "Ron Botella"},
            {BEBIDAS, "Stella"}, {BEBIDAS, "Old Parr 1/2"}, {BEBIDAS, "Old Parr Botella"},
            {BEBIDAS, "Buchanan 1/2"}, {BEBIDAS, "Buchanan Botella"}, {BEBIDAS, "Tequila Botella"}
    };

    /** Nombres tal como salen en el POS (informes reales) y algunos de la carta. */
    private static final String[] VENDIBLES = {
            // --- vistos en los informes reales del POS ---
            "BAGRE PLANCHA", "BANDEJA", "CAZUELA", "FIAMBRE", "FRIJOL COMPLETO", "LENGUA SALSA", "MARINILLA",
            "MEDIO FRIJOL", "MEDIO MONDONGO", "MEDIO SANCOCHO", "MONDONGO", "PECHUGA CHAMP 300G",
            "PECHUGA CHAMP 600G", "SANCOCHO", "SOBRE SALSA 300G", "SOBRE SALSA 600G", "SUPERBANDEJA",
            "TAZA FRIJOL", "TRUCHA CHAMPIÑON",
            "AGUA CON GAS", "AGUA SIN GAS", "CERVEZA CLUB DORADA", "CERVEZA STELLA", "COLA Y POLA",
            "GASEOSA BRETAÑA", "GASEOSA COCA COLA", "GASEOSA COCA COLA CERO", "GASEOSA COLOMBIANA",
            "GASEOSA MANZANA", "JARRA LIMONADA", "JARRA LIMONADA PAISA", "JUGO GUANABANA AGUA",
            "JUGO LULO AGUA", "JUGO MANGO AGUA", "JUGO MARACUYA AGUA", "JUGO MARACUYA LECHE", "LIMONADA COCO",
            "LIMONADA NATURAL", "LIMONADA PAISA", "MAZAMORRA", "ZUMO LIMON",
            "AREPA CON QUESITO", "CALENTADO ESPECIAL", "CALENTADO TODOTERRENO", "HUEVOS AL GUSTO",
            "ENSALADA ACOMPAÑAMIENTO", "PORCION DE ENSALADA", "AGUARDIENTE TRAGO DOBLE",
            "CAREPALO", "CEVICHE CHICHARRON", "PLATO CHICHARRON", "PLATO CHICHARRON PICADO",
            "SUPERCHICHARRON PICADO",
            "CHURRASCO 300G", "CHURRASCO 600G", "COSTILLA CERDO 300G", "LOMO CERDO 300G", "LOMO CERDO 600G",
            "LOMO RES 300G", "LOMO RES 600G", "PECHUGA PARRILLA 300G", "PUNTA DE ANCA 300G",
            "PUNTA DE ANCA 600G", "SOBRE PARRILLA 300G", "SOBRE PARRILLA 600G",
            "PORCION CARNE MOLIDA", "PORCION CHICHARRON PICADA", "PORCION FRANCESA", "PLATO MIXTO",
            // --- de la carta, aún no vistos en el POS (si el POS los escribe distinto saldrán como pendientes) ---
            "PLATO DE CHORIZO", "PLATO DE MORCILLA", "SUPERCHICHARRON", "CHORIZO CRUDO", "PORCION CHICHARRON",
            "PORCION CHORIZO", "SOBREBARRIGA SALSA 300G", "BAGRE SALSA", "TRUCHA PLANCHA", "TAZA MONDONGO",
            "TAZA SANCOCHO", "AJIACO", "MEDIO AJIACO", "AGUA BOTELLA", "CERVEZA POKER", "CERVEZA AGUILA LIGHT",
            "CERVEZA CORONA", "BOTELLA AGUARDIENTE ANTIOQUEÑO AZUL", "MEDIA AGUARDIENTE ANTIOQUEÑO",
            "BOTELLA RON MEDELLIN", "AGUARDIENTE TRAGO SENCILLO", "RON TRAGO DOBLE", "WHISKY OLD PARD TRAGO DOBLE"
    };

    /** Errores de tipeo conocidos del POS: {como sale en el PDF, producto vendible correcto}. */
    private static final String[][] ALIAS = {
            {"CHURRAASCO 300G", "CHURRASCO 300G"}
    };

    /**
     * Recetas: {producto vendible, insumo, cantidad en unidades}.
     * 300g = 1 unidad y 600g = 2. Los licores por trago y lo que no se controla (arroz, papa, morcilla,
     * limonadas, sopas...) no tienen receta: no descuentan nada.
     */
    private static final Object[][] RECETAS = {
            // Parrilla, salsas y pescados
            {"CHURRASCO 300G", "Churrasco", 1}, {"CHURRASCO 600G", "Churrasco", 2},
            {"COSTILLA CERDO 300G", "Costilla Cerdo", 1},
            {"LOMO CERDO 300G", "Lomo Cerdo", 1}, {"LOMO CERDO 600G", "Lomo Cerdo", 2},
            {"LOMO RES 300G", "Lomo Res", 1}, {"LOMO RES 600G", "Lomo Res", 2},
            {"PECHUGA PARRILLA 300G", "Pechuga", 1},
            {"PUNTA DE ANCA 300G", "Punta", 1}, {"PUNTA DE ANCA 600G", "Punta", 2},
            {"SOBRE PARRILLA 300G", "Sobrebarriga", 1}, {"SOBRE PARRILLA 600G", "Sobrebarriga", 2},
            {"SOBRE SALSA 300G", "Sobrebarriga", 1}, {"SOBRE SALSA 600G", "Sobrebarriga", 2},
            {"SOBREBARRIGA SALSA 300G", "Sobrebarriga", 1},
            {"PECHUGA CHAMP 300G", "Pechuga", 1}, {"PECHUGA CHAMP 600G", "Pechuga", 2},
            {"LENGUA SALSA", "Lengua", 1},
            {"BAGRE PLANCHA", "Bagre", 1}, {"BAGRE SALSA", "Bagre", 1},
            {"TRUCHA CHAMPIÑON", "Trucha", 1}, {"TRUCHA PLANCHA", "Trucha", 1},
            // Almuerzos (solo chicharrón, chorizo y huevo se controlan)
            {"BANDEJA", "Chicharron", 1}, {"BANDEJA", "Chorizos", 1}, {"BANDEJA", "Huevos", 1},
            {"SUPERBANDEJA", "Chicharron", 1}, {"SUPERBANDEJA", "Chorizos", 1}, {"SUPERBANDEJA", "Huevos", 1},
            {"CAZUELA", "X Chicharron", 0.5}, {"CAZUELA", "Chorizos", 1},
            {"FIAMBRE", "Chicharron", 1}, {"FIAMBRE", "Chorizos", 1}, {"FIAMBRE", "Huevos", 1},
            {"MARINILLA", "Huevos", 1},
            {"CALENTADO ESPECIAL", "Huevos", 1},
            {"CALENTADO TODOTERRENO", "Huevos", 1}, {"CALENTADO TODOTERRENO", "Chicharron", 1},
            {"FRIJOL COMPLETO", "Chicharron", 1}, {"MEDIO FRIJOL", "Chicharron", 1},
            // Para picar y porciones
            {"CAREPALO", "Chicharron", 1}, {"CAREPALO", "Chorizos", 1},
            {"PLATO CHICHARRON", "Chicharron", 1},
            {"PLATO CHICHARRON PICADO", "X Chicharron", 1},
            {"CEVICHE CHICHARRON", "X Chicharron", 1},
            {"SUPERCHICHARRON", "Chicharron", 1},
            {"SUPERCHICHARRON PICADO", "X Chicharron", 1},
            {"PORCION CHICHARRON PICADA", "X Chicharron", 1},
            {"PORCION CHICHARRON", "Chicharron", 1},
            {"PORCION CHORIZO", "Chorizos", 1},
            {"PLATO DE CHORIZO", "Chorizos", 1},
            {"CHORIZO CRUDO", "Chorizos", 1},
            {"PLATO MIXTO", "X Chicharron", 1}, {"PLATO MIXTO", "Chorizos", 2},
            {"HUEVOS AL GUSTO", "Huevos", 2},
            // Bebidas: 1 vendida = 1 unidad del insumo
            {"GASEOSA BRETAÑA", "Gaseosa", 1}, {"GASEOSA COCA COLA", "Gaseosa", 1},
            {"GASEOSA COCA COLA CERO", "Gaseosa", 1}, {"GASEOSA COLOMBIANA", "Gaseosa", 1},
            {"GASEOSA MANZANA", "Gaseosa", 1},
            {"AGUA CON GAS", "Agua", 1}, {"AGUA SIN GAS", "Agua", 1}, {"AGUA BOTELLA", "Agua", 1},
            {"JUGO GUANABANA AGUA", "Jugos", 1}, {"JUGO LULO AGUA", "Jugos", 1}, {"JUGO MANGO AGUA", "Jugos", 1},
            {"JUGO MARACUYA AGUA", "Jugos", 1}, {"JUGO MARACUYA LECHE", "Jugos", 1},
            {"LIMONADA COCO", "Limonada Coco", 1},
            {"COLA Y POLA", "Cola y Pola", 1},
            {"CERVEZA CLUB DORADA", "Club Colombia", 1}, {"CERVEZA STELLA", "Stella", 1},
            {"CERVEZA POKER", "Poker", 1}, {"CERVEZA AGUILA LIGHT", "Aguila", 1}, {"CERVEZA CORONA", "Corona", 1},
            // Licores: solo la botella o media botella vendida descuenta (el trago no)
            {"BOTELLA AGUARDIENTE ANTIOQUEÑO AZUL", "Guaro Botella", 1},
            {"MEDIA AGUARDIENTE ANTIOQUEÑO", "Guaro 1/2", 1},
            {"BOTELLA RON MEDELLIN", "Ron Botella", 1}
    };

    private final boolean habilitado;
    private final ProductoRepository productos;
    private final ProductoVendibleRepository vendibles;
    private final ProductoVendibleAliasRepository alias;
    private final RecetaDetalleRepository recetas;

    public DataSeeder(@Value("${app.seed.enabled:true}") boolean habilitado,
                      ProductoRepository productos, ProductoVendibleRepository vendibles,
                      ProductoVendibleAliasRepository alias, RecetaDetalleRepository recetas) {
        this.habilitado = habilitado;
        this.productos = productos;
        this.vendibles = vendibles;
        this.alias = alias;
        this.recetas = recetas;
    }

    @Override
    public void run(String... args) {
        if (!habilitado) {
            log.info("Carga inicial de catálogo desactivada (app.seed.enabled=false).");
            return;
        }
        sembrarProductos();
        sembrarVendibles();
        sembrarAlias();
        sembrarRecetas();
    }

    private void sembrarProductos() {
        Map<String, Producto> existentes = new HashMap<>();
        for (Producto p : productos.findAll()) {
            existentes.put(Texto.clave(p.getNombre()), p);
        }
        int creados = 0;
        for (String[] fila : PRODUCTOS) {
            Producto p = existentes.get(Texto.clave(fila[1]));
            if (p == null) {
                p = new Producto();
                p.setNombre(fila[1]);
                p.setStockActual(BigDecimal.ZERO);
                p.setStockMinimo(BigDecimal.TEN);
                p.setCategoria(fila[0]);
                productos.save(p);
                creados++;
            } else if (p.getCategoria() == null) {
                p.setCategoria(fila[0]);
                productos.save(p);
            }
        }
        log.info("Insumos: {} creados, {} en total.", creados, productos.count());
    }

    private void sembrarVendibles() {
        Map<String, ProductoVendible> existentes = mapaVendibles();
        int creados = 0;
        for (String nombre : VENDIBLES) {
            if (!existentes.containsKey(Texto.clave(nombre))) {
                ProductoVendible v = new ProductoVendible();
                v.setNombre(nombre);
                vendibles.save(v);
                creados++;
            }
        }
        log.info("Productos vendibles: {} creados, {} en total.", creados, vendibles.count());
    }

    private void sembrarAlias() {
        Map<String, ProductoVendible> porClave = mapaVendibles();
        Map<String, Boolean> yaAlias = new HashMap<>();
        for (ProductoVendibleAlias a : alias.findAll()) {
            yaAlias.put(Texto.clave(a.getNombreComoApareceEnPdf()), true);
        }
        for (String[] par : ALIAS) {
            ProductoVendible destino = porClave.get(Texto.clave(par[1]));
            if (destino != null && !yaAlias.containsKey(Texto.clave(par[0]))
                    && !porClave.containsKey(Texto.clave(par[0]))) {
                ProductoVendibleAlias a = new ProductoVendibleAlias();
                a.setNombreComoApareceEnPdf(par[0]);
                a.setProductoVendible(destino);
                alias.save(a);
            }
        }
    }

    private void sembrarRecetas() {
        if (recetas.count() > 0) {
            log.info("Ya hay recetas guardadas: no se siembran las recetas iniciales.");
            return;
        }
        Map<String, ProductoVendible> vendiblesPorClave = mapaVendibles();
        Map<String, Producto> productosPorClave = new HashMap<>();
        for (Producto p : productos.findAll()) {
            productosPorClave.put(Texto.clave(p.getNombre()), p);
        }
        int lineas = 0;
        for (Object[] fila : RECETAS) {
            ProductoVendible v = vendiblesPorClave.get(Texto.clave((String) fila[0]));
            Producto p = productosPorClave.get(Texto.clave((String) fila[1]));
            if (v == null || p == null) {
                log.warn("Receta omitida: {} -> {} (no existe en la base de datos)", fila[0], fila[1]);
                continue;
            }
            RecetaDetalle r = new RecetaDetalle();
            r.setProductoVendible(v);
            r.setProducto(p);
            r.setCantidad(new BigDecimal(fila[2].toString()));
            recetas.save(r);
            lineas++;
        }
        log.info("Recetas iniciales sembradas: {} líneas.", lineas);
    }

    private Map<String, ProductoVendible> mapaVendibles() {
        Map<String, ProductoVendible> mapa = new HashMap<>();
        for (ProductoVendible v : vendibles.findAll()) {
            mapa.put(Texto.clave(v.getNombre()), v);
        }
        return mapa;
    }
}
