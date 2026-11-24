package com.domina.erp.ui.modulos.ventas;

import com.domina.erp.terceros.dto.ClienteResumenResponse;
import com.domina.erp.terceros.entity.TipoCliente;
import com.domina.erp.terceros.entity.TipoDocumento;
import com.domina.erp.ui.modulos.ventas.pos.LineaCarrito;
import com.domina.erp.ui.modulos.ventas.pos.VariantePos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RespaldoVentaTest {

    private static final VariantePos LATTE_G = new VariantePos(22, "Latte", "Grande", new BigDecimal("9.50"));
    private static final VariantePos AGUA = new VariantePos(71, "Agua", "", new BigDecimal("3.00"));
    private static final ClienteResumenResponse ANA = new ClienteResumenResponse(9L, TipoCliente.PERSONA,
            "Ana Díaz", TipoDocumento.DNI, "12345678");

    @Test
    void idaYVueltaPorJson() {
        List<LineaCarrito> carrito = List.of(new LineaCarrito(LATTE_G, 2), new LineaCarrito(AGUA, 1));
        String json = RespaldoVenta.de(carrito, ANA, "2026-11-22T10:42:05").aJson();
        RespaldoVenta r = RespaldoVenta.deJson(json).orElseThrow();
        assertThat(r.lineasCarrito()).isEqualTo(carrito);
        assertThat(r.clienteCombo()).isEqualTo(ANA);
        assertThat(r.guardado()).isEqualTo("2026-11-22T10:42:05");
        assertThat(r.vacio()).isFalse();
        assertThat(json).contains("\"version\"").contains("Ana Díaz");
    }

    @Test
    void sinClienteYCarritoVacio() {
        RespaldoVenta r = RespaldoVenta.deJson(RespaldoVenta.de(List.of(), null, null).aJson()).orElseThrow();
        assertThat(r.vacio()).isTrue();
        assertThat(r.clienteCombo()).isNull();
    }

    @Test
    void textoDanadoOtraVersionOCamposExtra() {
        assertThat(RespaldoVenta.deJson("{no es json")).isEmpty();
        assertThat(RespaldoVenta.deJson("   ")).isEmpty();
        assertThat(RespaldoVenta.deJson(null)).isEmpty();
        assertThat(RespaldoVenta.deJson("{\"version\":2,\"lineas\":[]}")).isEmpty();
        RespaldoVenta r = RespaldoVenta.deJson("{\"version\":1,\"futuro\":true,\"lineas\":["
                + "{\"idVariante\":22,\"producto\":\"Latte\",\"variante\":\"Grande\",\"precio\":9.5,\"cantidad\":2},"
                + "{\"idVariante\":22,\"producto\":\"Latte\",\"variante\":\"Grande\",\"precio\":9.5,\"cantidad\":1},"
                + "{\"idVariante\":71,\"producto\":\"Agua\",\"precio\":3,\"cantidad\":0}]}").orElseThrow();
        // Se ignoran las repetidas y las cantidades < 1.
        assertThat(r.lineasCarrito()).extracting(LineaCarrito::cantidad).containsExactly(2);
    }

    @Test
    void archivoGuardaLeeYBorraRespetandoElOrden(@TempDir Path dir) throws Exception {
        ArchivoVentaEnCurso a = ArchivoVentaEnCurso.enCarpetaDatos(dir);
        assertThat(a.ruta()).isEqualTo(dir.resolve("pos").resolve("venta-en-curso.json"));
        assertThat(a.leer()).isEmpty();

        String uno = RespaldoVenta.de(List.of(new LineaCarrito(AGUA, 1)), null, null).aJson();
        String dos = RespaldoVenta.de(List.of(new LineaCarrito(AGUA, 2)), ANA, null).aJson();
        a.guardar(2, dos);
        a.guardar(1, uno); // llega tarde: se ignora
        assertThat(a.leer().orElseThrow().lineasCarrito().get(0).cantidad()).isEqualTo(2);

        a.borrar(3);
        assertThat(Files.exists(a.ruta())).isFalse();
        a.guardar(3, uno); // misma orden que el borrado: se ignora
        assertThat(a.leer()).isEmpty();

        a.guardar(4, RespaldoVenta.de(List.of(), null, null).aJson());
        assertThat(a.leer()).as("un respaldo vacío no se ofrece").isEmpty();
        Files.writeString(a.ruta(), "{roto");
        assertThat(a.leer()).isEmpty();
    }
}
