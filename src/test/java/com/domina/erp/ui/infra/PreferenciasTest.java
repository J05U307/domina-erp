package com.domina.erp.ui.infra;

import com.domina.erp.ui.tema.Tema;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.prefs.Preferences;

import static org.assertj.core.api.Assertions.assertThat;

class PreferenciasTest {

    private Preferences nodo;
    private Preferencias preferencias;

    @BeforeEach
    void preparar() {
        nodo = Preferences.userRoot().node("domina-test-" + System.nanoTime());
        preferencias = new Preferencias(nodo);
    }

    @AfterEach
    void limpiar() throws Exception {
        nodo.removeNode();
    }

    @Test
    void valoresPorDefecto() {
        assertThat(preferencias.getTema()).isEqualTo(Tema.Modo.CLARO);
        assertThat(preferencias.isReducirAnimaciones()).isFalse();
        assertThat(preferencias.isRecordarUsuario()).isFalse();
        assertThat(preferencias.getUltimoUsuario()).isEmpty();
        assertThat(preferencias.isSidebarColapsado()).isFalse();
        Preferencias.EstadoVentana v = preferencias.getVentana();
        assertThat(v.tienePosicion()).isFalse();
        assertThat(v.ancho()).isEqualTo(Preferencias.ANCHO_INICIAL);
        assertThat(v.alto()).isEqualTo(Preferencias.ALTO_INICIAL);
    }

    @Test
    void guardaYRecuperaValores() {
        preferencias.setTema(Tema.Modo.OSCURO);
        preferencias.setReducirAnimaciones(true);
        preferencias.setSidebarColapsado(true);
        preferencias.setVentana(new Preferencias.EstadoVentana(10, 20, 1400, 900, true));

        Preferencias otra = new Preferencias(nodo);
        assertThat(otra.getTema()).isEqualTo(Tema.Modo.OSCURO);
        assertThat(otra.isReducirAnimaciones()).isTrue();
        assertThat(otra.isSidebarColapsado()).isTrue();
        assertThat(otra.getVentana()).isEqualTo(new Preferencias.EstadoVentana(10, 20, 1400, 900, true));
    }

    @Test
    void recordarUsuarioGuardaYOlvida() {
        preferencias.recordarUsuario(true, "admin");
        assertThat(preferencias.isRecordarUsuario()).isTrue();
        assertThat(preferencias.getUltimoUsuario()).contains("admin");

        preferencias.recordarUsuario(false, "admin");
        assertThat(preferencias.isRecordarUsuario()).isFalse();
        assertThat(preferencias.getUltimoUsuario()).isEmpty();
    }

    @Test
    void temaInvalidoVuelveAClaro() {
        nodo.put(Preferencias.TEMA, "MORADO");
        assertThat(preferencias.getTema()).isEqualTo(Tema.Modo.CLARO);
    }
}
