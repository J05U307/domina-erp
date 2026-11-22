package com.domina.erp.terceros.consulta;

import com.domina.erp.terceros.consulta.dominio.DatosEmpresa;
import com.domina.erp.terceros.consulta.dominio.DatosPersona;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsultaIdentidadConCacheTest {

    private final ConsultaIdentidadFalsa delegado = new ConsultaIdentidadFalsa();
    private final RelojMovible reloj = new RelojMovible();
    private final ConsultaIdentidadConCache cache =
            new ConsultaIdentidadConCache(delegado, Duration.ofMinutes(60), 2, reloj);

    @Test
    void segundaLlamadaNoLlegaAlDelegado() {
        delegado.persona = new DatosPersona("12345678", "ANA", "RUIZ", "PAZ");

        assertEquals("ANA", cache.porDni("12345678").orElseThrow().nombres());
        assertEquals("ANA", cache.porDni("12345678").orElseThrow().nombres());
        assertEquals(1, delegado.llamadas);
    }

    @Test
    void expiraConElTtl() {
        delegado.empresa = new DatosEmpresa("20131312955", "SUNAT", "ACTIVO", "HABIDO", null);

        cache.porRuc("20131312955");
        reloj.avanzar(Duration.ofMinutes(59));
        cache.porRuc("20131312955");
        assertEquals(1, delegado.llamadas);

        reloj.avanzar(Duration.ofMinutes(2));
        cache.porRuc("20131312955");
        assertEquals(2, delegado.llamadas);
    }

    @Test
    void noEncontradoSeCacheaPorMenosTiempo() {
        assertTrue(cache.porDni("11111111").isEmpty());
        assertTrue(cache.porDni("11111111").isEmpty());
        assertEquals(1, delegado.llamadas);

        reloj.avanzar(Duration.ofMinutes(11));
        cache.porDni("11111111");
        assertEquals(2, delegado.llamadas);
    }

    @Test
    void losFallosNoSeCachean() {
        delegado.fallar = true;
        assertThrows(ConsultaNoDisponibleException.class, () -> cache.porDni("12345678"));

        delegado.fallar = false;
        delegado.persona = new DatosPersona("12345678", "ANA", null, null);
        assertEquals("ANA", cache.porDni("12345678").orElseThrow().nombres());
        assertEquals(2, delegado.llamadas);
    }

    @Test
    void respetaElTamanoMaximo() {
        cache.porDni("00000001");
        cache.porDni("00000002");
        cache.porDni("00000003");
        cache.porDni("00000001");
        assertEquals(4, delegado.llamadas);
    }

    static final class RelojMovible extends Clock {
        private Instant ahora = Instant.parse("2026-01-01T00:00:00Z");

        void avanzar(Duration d) {
            ahora = ahora.plus(d);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return ahora;
        }
    }

    /** Doble de prueba del puerto, también usado por el test del servicio. */
    static final class ConsultaIdentidadFalsa implements ConsultaIdentidad {
        DatosPersona persona;
        DatosEmpresa empresa;
        boolean fallar;
        boolean disponible = true;
        int llamadas;

        @Override
        public Optional<DatosPersona> porDni(String dni) {
            llamadas++;
            if (fallar) {
                throw new ConsultaNoDisponibleException("caído");
            }
            return Optional.ofNullable(persona);
        }

        @Override
        public Optional<DatosEmpresa> porRuc(String ruc) {
            llamadas++;
            if (fallar) {
                throw new ConsultaNoDisponibleException("caído");
            }
            return Optional.ofNullable(empresa);
        }

        @Override
        public boolean disponible() {
            return disponible;
        }
    }
}
