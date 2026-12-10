package com.inventario.backend.util;

import java.math.BigDecimal;
import java.util.regex.Pattern;

public final class TotalPos {
    private static final String IMPORTE = "(?:[0-9]{1,3}(?:,[0-9]{3})+|[0-9]{1,3}(?:\\.[0-9]{3})+|[0-9]+)";
    private static final String SALTO = "\\h*\\R(?:\\h*\\R)*\\h*";
    private static final String SEP = "(?:\\h+|" + SALTO + ")";
    private static final Pattern PIE_COLUMNAS = Pattern.compile("^\\h*SUBTOTAL" + SALTO + "TOTAL" + SALTO + "VENTA" + SALTO, Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);
    private static final Pattern TOTAL = Pattern.compile(
            "^\\h*SUBTOTAL" + SALTO + "TOTAL" + SALTO + "VENTA" + SALTO
            + IMPORTE + SALTO + "(?<columna>" + IMPORTE + ")\\h*$"
            + "|^\\h*TOTAL" + SEP + "VENTA" + SEP + "(?<directo>" + IMPORTE + ")\\h*$"
            + "|^\\h*TOTAL" + SEP + "(?<intermedio>" + IMPORTE + ")" + SEP + "VENTA\\h*$",
            Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);

    private TotalPos() {}

    public static BigDecimal extraer(String texto) {
        if (texto == null) return null;
        var coincidencias = TOTAL.matcher(texto);
        var pies = PIE_COLUMNAS.matcher(texto);
        while (pies.find()) {
            var pie = TOTAL.matcher(texto);
            if (!pie.find(pies.start()) || pie.start() != pies.start() || pie.group("columna") == null) return null;
        }
        BigDecimal total = null;
        while (coincidencias.find()) {
            String importe = coincidencias.group("columna");
            if (importe == null) importe = coincidencias.group("directo");
            if (importe == null) importe = coincidencias.group("intermedio");
            BigDecimal valor = new BigDecimal(importe.replace(",", "").replace(".", ""));
            if (total != null && total.compareTo(valor) != 0) return null;
            total = valor;
        }
        return total;
    }
}
