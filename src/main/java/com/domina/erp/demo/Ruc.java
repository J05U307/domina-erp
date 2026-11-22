package com.domina.erp.demo;

/**
 * Dígito verificador del RUC peruano (SUNAT, módulo 11): pesos 5,4,3,2,7,6,5,4,3,2 sobre los 10
 * primeros dígitos; dígito = 11 − (suma mod 11), con 10 → 0 y 11 → 1.
 */
final class Ruc {

    private static final int[] PESOS = {5, 4, 3, 2, 7, 6, 5, 4, 3, 2};

    private Ruc() {
    }

    /** Agrega el dígito verificador a los 10 primeros dígitos. */
    static String completar(String base) {
        if (base == null || !base.matches("\\d{10}")) {
            throw new IllegalArgumentException("La base del RUC debe tener 10 dígitos: " + base);
        }
        return base + digito(base);
    }

    /** true si tiene 11 dígitos y el verificador es correcto. */
    static boolean esValido(String ruc) {
        return ruc != null && ruc.matches("\\d{11}") && digito(ruc.substring(0, 10)) == ruc.charAt(10) - '0';
    }

    private static int digito(String base) {
        int suma = 0;
        for (int i = 0; i < PESOS.length; i++) {
            suma += (base.charAt(i) - '0') * PESOS[i];
        }
        int resto = 11 - (suma % 11);
        return resto == 10 ? 0 : resto == 11 ? 1 : resto;
    }
}
