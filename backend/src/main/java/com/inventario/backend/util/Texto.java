package com.inventario.backend.util;

import java.text.Normalizer;
import java.util.Locale;

public final class Texto {

    private Texto() {
    }

    /**
     * Clave de comparación de nombres: sin tildes, en mayúsculas, sin signos raros
     * y con espacios simples. Así "Champiñón", "CHAMPIÑON " y "champinon" son iguales.
     */
    public static String clave(String s) {
        if (s == null) {
            return "";
        }
        String t = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return t.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9/]+", " ").trim();
    }

    /** Quita espacios sobrantes pero conserva el texto original. */
    public static String limpiar(String s) {
        return s == null ? "" : s.trim().replaceAll("\\s+", " ");
    }
}
