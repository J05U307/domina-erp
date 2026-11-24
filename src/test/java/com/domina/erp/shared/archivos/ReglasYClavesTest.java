package com.domina.erp.shared.archivos;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReglasYClavesTest {

    private final ReglasArchivos reglas = new ReglasArchivos(1000);

    @Test
    void aceptaPdfPngJpgPorExtensionYContenido() {
        assertThat(reglas.validar("Factura.PDF", 10, Muestras.pdf())).isEqualTo(TipoArchivo.PDF);
        assertThat(reglas.validar("foto.png", 10, Muestras.png())).isEqualTo(TipoArchivo.PNG);
        assertThat(reglas.validar("foto.jpeg", 10, Muestras.jpeg())).isEqualTo(TipoArchivo.JPEG);
        // Imagen con la extensión cambiada: se queda el tipo real.
        assertThat(reglas.validar("foto.jpg", 10, Muestras.png())).isEqualTo(TipoArchivo.PNG);
    }

    @Test
    void rechazaTiposNoPermitidosYContenidoFalso() {
        assertThatThrownBy(() -> reglas.validar("virus.exe", 10, null))
                .isInstanceOf(ArchivoNoValidoException.class)
                .extracting("codigo").isEqualTo(ArchivoNoValidoException.TIPO_NO_PERMITIDO);
        assertThatThrownBy(() -> reglas.validar("foto.webp", 10, null))
                .extracting("codigo").isEqualTo(ArchivoNoValidoException.TIPO_NO_PERMITIDO);
        assertThatThrownBy(() -> reglas.validar("falso.pdf", 10, "hola".getBytes()))
                .extracting("codigo").isEqualTo(ArchivoNoValidoException.TIPO_NO_PERMITIDO);
        assertThatThrownBy(() -> reglas.validar("foto.png", 10, Muestras.pdf()))
                .extracting("codigo").isEqualTo(ArchivoNoValidoException.TIPO_NO_PERMITIDO);
    }

    @Test
    void validaTamano() {
        assertThatThrownBy(() -> reglas.validar("a.pdf", 0, null))
                .extracting("codigo").isEqualTo(ArchivoNoValidoException.VACIO);
        assertThatThrownBy(() -> reglas.validar("a.pdf", 1001, null))
                .extracting("codigo").isEqualTo(ArchivoNoValidoException.DEMASIADO_GRANDE);
        assertThat(ReglasArchivos.tamanoLegible(512)).isEqualTo("512 B");
        assertThat(ReglasArchivos.tamanoLegible(10L * 1024 * 1024)).isEqualTo("10 MB");
        assertThat(ReglasArchivos.tamanoLegible(1536L * 1024)).isEqualTo("1.5 MB");
    }

    @Test
    void armaClavesSaneadas() {
        UUID id = UUID.fromString("00000000-0000-0000-0000-000000000001");
        String clave = ClavesArchivos.nueva("Compras", "Factura N.º 001 (Lácteos).PDF", TipoArchivo.PDF,
                LocalDate.of(2026, 11, 5), id);
        assertThat(clave).isEqualTo("compras/2026/11/" + id + "-factura-n-o-001-lacteos.pdf");
        assertThat(ClavesArchivos.validar(clave)).isEqualTo(clave);
        assertThat(ClavesArchivos.sanear("../../etc/passwd")).isEqualTo("passwd");
        assertThat(ClavesArchivos.sanear("???.png")).isEqualTo("archivo");
    }

    @Test
    void rechazaClavesYCarpetasPeligrosas() {
        for (String mala : new String[]{"../secreto.pdf", "/etc/passwd", "compras/../../x.pdf", "compras\\x.pdf",
                "C:/x.pdf", "solo", "", "compras/./x.pdf"}) {
            assertThatThrownBy(() -> ClavesArchivos.validar(mala)).as(mala).isInstanceOf(ArchivoNoValidoException.class);
        }
        assertThatThrownBy(() -> ClavesArchivos.carpetaValida("../fuera")).isInstanceOf(ArchivoNoValidoException.class);
        assertThat(ClavesArchivos.carpetaValida("/Ventas/Tickets/")).isEqualTo("ventas/tickets");
    }

    @Test
    void configR2NoMuestraSecretos() {
        ConfigR2 c = new ConfigR2("cuenta", "LLAVE-ID", "SECRETO-123", "bucket", "");
        assertThat(c.completa()).isTrue();
        assertThat(c.endpointEfectivo()).isEqualTo("https://cuenta.r2.cloudflarestorage.com");
        assertThat(c.toString()).doesNotContain("SECRETO-123").doesNotContain("LLAVE-ID");
        assertThat(new ConfigR2("", "", "", "b", "").faltantes())
                .isEqualTo("R2_ACCOUNT_ID R2_ACCESS_KEY_ID R2_SECRET_ACCESS_KEY");
    }
}
