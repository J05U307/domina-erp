package com.domina.erp.ui.tema;

import javafx.util.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DuracionesTest {

    @AfterEach
    void restaurar() {
        Duraciones.usarFuente(() -> false);
    }

    @Test
    void conReducirAnimacionesTodasSonCero() {
        Duraciones.usarFuente(() -> true);

        assertThat(Duraciones.reducidas()).isTrue();
        assertThat(Duraciones.rapida()).isEqualTo(Duration.ZERO);
        assertThat(Duraciones.normal()).isEqualTo(Duration.ZERO);
        assertThat(Duraciones.lenta()).isEqualTo(Duration.ZERO);
        assertThat(Duraciones.conteo()).isEqualTo(Duration.ZERO);
        assertThat(Duraciones.de(500)).isEqualTo(Duration.ZERO);
    }

    @Test
    void sinReducirNormalEs200Ms() {
        Duraciones.usarFuente(() -> false);

        assertThat(Duraciones.reducidas()).isFalse();
        assertThat(Duraciones.normal()).isEqualTo(Duration.millis(200));
    }
}
