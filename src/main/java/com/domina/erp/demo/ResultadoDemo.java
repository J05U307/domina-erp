package com.domina.erp.demo;

/** Resultado de una ejecución del cargador; {@link Codigo#salida()} es el código de salida del proceso. */
public record ResultadoDemo(Codigo codigo, String mensaje, String resumen) {

    public enum Codigo {
        CARGADO(0),
        SIN_ADMINISTRADOR(2),
        YA_HAY_DATOS(3);

        private final int salida;

        Codigo(int salida) {
            this.salida = salida;
        }

        public int salida() {
            return salida;
        }
    }

    public boolean cargado() {
        return codigo == Codigo.CARGADO;
    }
}
