package com.inventario.backend.util;
import java.math.BigDecimal;
import java.util.regex.Pattern;
public final class TotalPos {
    private static final Pattern TOTAL = Pattern.compile("(?im)^\\s*TOTAL(?:[ \\t]+VENTA)?[ \\t]+([0-9][0-9,]*)(?:[ \\t]+VENTA)?[ \\t]*$");
    public static BigDecimal extraer(String texto) {
        var m = TOTAL.matcher(texto); BigDecimal valor = null;
        while (m.find()) valor = new BigDecimal(m.group(1).replace(",", ""));
        return valor;
    }
}
