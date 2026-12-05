package com.inventario.backend.util;

import com.inventario.backend.dto.LineaVentaExtraida;
import org.springframework.stereotype.Component;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Convierte el texto crudo del "Informe Fiscal - Artículos vendidos" en líneas estructuradas. */
@Component
public class ParserVentasPdf {

    // Si aparece una categoría nueva en un PDF futuro, hay que agregarla aquí.
    private static final Set<String> CATEGORIAS = Set.of(
            "ALMUERZO", "BEBIDAS", "DESAYUNO", "ENSALADAS",
            "LICORES", "PARA PICAR", "PARRILLA", "PORCIONES"
    );

    // Línea que es SOLO cantidad + valor (el nombre quedó en líneas anteriores)
    private static final Pattern SOLO_NUMEROS = Pattern.compile("^(\\d+)\\s+([\\d.,]+)$");

    // Línea normal: nombre + cantidad + valor
    private static final Pattern NOMBRE_Y_NUMEROS = Pattern.compile("^(.+?)\\s+(\\d+)\\s+([\\d.,]+)$");

    // Subtotal de categoría: "625,000Total Linea" o "Total Linea 625,000"
    private static final Pattern TOTAL_LINEA =
            Pattern.compile("^(?:[\\d.,]+\\s*Total Linea|Total Linea\\s*[\\d.,]+)$");

    private static final Pattern FECHA_TEXTO =
            Pattern.compile("Fecha:\\s*(\\d{1,2})[-/ ]([A-Za-z]{3,})[-/ ](\\d{4})", Pattern.CASE_INSENSITIVE);
    private static final Pattern FECHA_NUMERICA =
            Pattern.compile("Fecha:\\s*(\\d{1,2})[-/](\\d{1,2})[-/](\\d{4})", Pattern.CASE_INSENSITIVE);

    private static final Map<String, Integer> MESES = Map.ofEntries(
            Map.entry("ene", 1), Map.entry("jan", 1), Map.entry("feb", 2), Map.entry("mar", 3),
            Map.entry("abr", 4), Map.entry("apr", 4), Map.entry("may", 5), Map.entry("jun", 6),
            Map.entry("jul", 7), Map.entry("ago", 8), Map.entry("aug", 8), Map.entry("sep", 9),
            Map.entry("oct", 10), Map.entry("nov", 11), Map.entry("dic", 12), Map.entry("dec", 12)
    );

    public List<LineaVentaExtraida> parsear(String textoPdf) {
        List<LineaVentaExtraida> resultado = new ArrayList<>();
        List<String> buffer = new ArrayList<>(); // fragmentos de nombre acumulados
        String categoriaActual = null;

        for (String lineaCruda : textoPdf.split("\\r?\\n")) {
            String linea = lineaCruda.trim();

            if (linea.isEmpty()) {
                continue;
            }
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

            Matcher soloNumeros = SOLO_NUMEROS.matcher(linea);
            if (soloNumeros.matches()) {
                agregar(resultado, categoriaActual, String.join(" ", buffer), soloNumeros.group(1));
                buffer.clear();
                continue;
            }

            Matcher nombreYNumeros = NOMBRE_Y_NUMEROS.matcher(linea);
            if (nombreYNumeros.matches()) {
                buffer.add(nombreYNumeros.group(1));
                agregar(resultado, categoriaActual, String.join(" ", buffer), nombreYNumeros.group(2));
                buffer.clear();
                continue;
            }

            // Fragmento de nombre que continúa en la siguiente línea.
            buffer.add(linea);
        }
        return resultado;
    }

    /** Busca "Fecha: 07-Sep-2026" (o dd/MM/yyyy) en el encabezado del informe. */
    public Optional<LocalDate> detectarFecha(String texto) {
        Matcher m = FECHA_TEXTO.matcher(texto);
        if (m.find()) {
            Integer mes = MESES.get(m.group(2).toLowerCase(Locale.ROOT).substring(0, 3));
            if (mes != null) {
                try {
                    return Optional.of(LocalDate.of(Integer.parseInt(m.group(3)), mes, Integer.parseInt(m.group(1))));
                } catch (DateTimeException e) {
                    // intenta el otro formato
                }
            }
        }
        Matcher n = FECHA_NUMERICA.matcher(texto);
        if (n.find()) {
            try {
                return Optional.of(LocalDate.of(
                        Integer.parseInt(n.group(3)), Integer.parseInt(n.group(2)), Integer.parseInt(n.group(1))));
            } catch (DateTimeException e) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    private void agregar(List<LineaVentaExtraida> resultado, String categoria, String nombre, String cantidad) {
        String limpio = Texto.limpiar(nombre);
        if (categoria == null || limpio.isEmpty()) {
            return;
        }
        resultado.add(new LineaVentaExtraida(categoria, limpio, Integer.parseInt(cantidad)));
    }
}
