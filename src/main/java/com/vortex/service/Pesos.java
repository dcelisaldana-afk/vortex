package com.vortex.service;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

/** Formatea pesos colombianos para los correos: 89900 -> "$ 89.900"; 0 -> "Gratis". */
public final class Pesos {

    private static final DecimalFormatSymbols SIMBOLOS = new DecimalFormatSymbols();

    static {
        SIMBOLOS.setGroupingSeparator('.');
    }

    private Pesos() {
    }

    public static String formato(Integer valor) {
        if (valor == null || valor == 0) {
            return "Gratis";
        }
        return "$ " + new DecimalFormat("#,##0", SIMBOLOS).format(valor);
    }
}
