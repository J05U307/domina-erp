package com.domina.erp.ui.componentes.basicos;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Solo métodos estáticos: Avatar extiende un Node de JavaFX y no se instancia aquí. */
class AvatarTest {

    @Test
    void inicialesDeNombreYApellido() {
        assertThat(Avatar.iniciales("Ana María", "Pérez Soto")).isEqualTo("AP");
    }

    @Test
    void sinNombresDevuelveInterrogacion() {
        assertThat(Avatar.iniciales(null, null)).isEqualTo("?");
        assertThat(Avatar.iniciales("  ", "")).isEqualTo("?");
    }

    @Test
    void unSoloNombreDaUnaLetra() {
        assertThat(Avatar.iniciales("ana", null)).isEqualTo("A");
        assertThat(Avatar.iniciales(null, "pérez")).isEqualTo("P");
    }

    @Test
    void indiceColorEstableYEnRango() {
        String[] nombres = {"Ana Pérez", "Luis Ramírez", "", "Zoe", "Carlos Quispe Mamani"};
        for (String nombre : nombres) {
            int indice = Avatar.indiceColor(nombre);
            assertThat(indice).isBetween(0, 5);
            assertThat(Avatar.indiceColor(nombre)).isEqualTo(indice);
        }
        assertThat(Avatar.indiceColor(null)).isBetween(0, 5);
        assertThat(Avatar.COLORES).isEqualTo(6);
    }
}
