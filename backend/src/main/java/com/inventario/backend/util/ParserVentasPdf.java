package com.inventario.backend.util;

import com.inventario.backend.dto.LineaVentaExtraida;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ParserVentasPdf {

    private static final Set<String> CATEGORIAS = Set.of(
            "ALMUERZO", "BEBIDAS", "DESAYUNO", "ENSALADAS",
            "LICORES", "PARA PICAR", "PARRILLA", "PORCIONES"
    );

    // Línea que es SOLO cantidad + valor (el nombre quedó en líneas anteriores)
    private static final Pattern PURE_NUMBERS =
            Pattern.compile("^(\\d+)\\s+([\\d.,]+)$");

    // Línea normal: nombre + cantidad + valor, todo junto
    private static final Pattern NAME_WITH_NUMBERS =
            Pattern.compile("^(.+?)\\s+(\\d+)\\s+([\\d.,]+)$");

    // Línea de subtotal por categoría, ej: "625,000Total Linea"
    private static final Pattern TOTAL_LINEA =
            Pattern.compile("^[\\d.,]+Total Linea$");

    public List<LineaVentaExtraida> parsear(String textoPdf) {
        List<LineaVentaExtraida> resultado = new ArrayList<>();
        List<String> buffer = new ArrayList<>(); // fragmentos de nombre acumulados
        String categoriaActual = null;

        for (String lineaCruda : textoPdf.split("\\r?\\n")) {
            String linea = lineaCruda.trim();

            if (linea.isEmpty()) continue;

            if (linea.equals("SUBTOTAL")) {
                break; // de aquí en adelante solo hay totales del documento
            }

            if (TOTAL_LINEA.matcher(linea).matches()) {
                buffer.clear();
                continue;
            }

            if (CATEGORIAS.contains(linea)) {
                categoriaActual = linea;
                buffer.clear();
                continue;
            }

            Matcher soloNumeros = PURE_NUMBERS.matcher(linea);
            if (soloNumeros.matches()) {
                agregarSiValido(resultado, categoriaActual,
                        String.join(" ", buffer).trim(), soloNumeros.group(1));
                buffer.clear();
                continue;
            }

            Matcher nombreYNumeros = NAME_WITH_NUMBERS.matcher(linea);
            if (nombreYNumeros.matches()) {
                buffer.add(nombreYNumeros.group(1));
                agregarSiValido(resultado, categoriaActual,
                        String.join(" ", buffer).trim(), nombreYNumeros.group(2));
                buffer.clear();
                continue;
            }

            // No es ninguno de los casos anteriores: es un fragmento
            // de nombre que continúa en la siguiente línea.
            buffer.add(linea);
        }

        return resultado;
    }

    private void agregarSiValido(List<LineaVentaExtraida> resultado,
                                   String categoria, String nombre,
                                   String cantidadTexto) {
        if (categoria == null || nombre.isBlank()) return;

        LineaVentaExtraida linea = new LineaVentaExtraida();
        linea.setCategoria(categoria);
        linea.setDescripcion(nombre);
        linea.setCantidadVendida(Integer.parseInt(cantidadTexto));
        resultado.add(linea);
    }
}