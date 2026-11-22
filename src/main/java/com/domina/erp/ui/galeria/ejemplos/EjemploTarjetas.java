package com.domina.erp.ui.galeria.ejemplos;

import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.overlays.ModalFormulario;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.comun.menu.PaginaMenu;
import com.domina.erp.ui.plantillas.ConfigTarjetas;
import com.domina.erp.ui.plantillas.PantallaTarjetas;
import com.domina.erp.ui.tema.Iconos;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** {@code PantallaTarjetas} al estilo de Unidades de medida: tarjetas agrupadas por magnitud. */
public class EjemploTarjetas extends PantallaTarjetas<EjemploTarjetas.Unidad> {

    public record Unidad(Long id, String nombre, String simbolo, String magnitud, BigDecimal factor, Estado estado) {
        String equivalencia() {
            return "1 " + simbolo + " = " + factor.stripTrailingZeros().toPlainString() + " (base)";
        }
    }

    private final List<Unidad> datos = new ArrayList<>(List.of(
            new Unidad(1L, "Gramo", "g", "Masa", BigDecimal.ONE, Estado.ACTIVO),
            new Unidad(2L, "Kilogramo", "kg", "Masa", new BigDecimal("1000"), Estado.ACTIVO),
            new Unidad(3L, "Mililitro", "ml", "Volumen", BigDecimal.ONE, Estado.ACTIVO),
            new Unidad(4L, "Litro", "L", "Volumen", new BigDecimal("1000"), Estado.ACTIVO),
            new Unidad(5L, "Onza líquida", "oz", "Volumen", new BigDecimal("29.57"), Estado.INACTIVO),
            new Unidad(6L, "Unidad", "u", "Unidad", BigDecimal.ONE, Estado.ACTIVO)));

    @Override
    protected void configurar(ConfigTarjetas<Unidad> c) {
        c.pagina(PaginaMenu.UNIDADES).icono(Iconos.UNIDAD)
         .subtitulo("Cómo se miden los insumos")
         .escritura(Roles.ADMINISTRADOR)
         .origenLocal(this::listar)
         .busquedaPor(Unidad::nombre, Unidad::simbolo)
         .filtroEstado(Unidad::estado)
         .porDefecto(u -> Iconos.UNIDAD, u -> u.nombre() + " (" + u.simbolo() + ")", Unidad::equivalencia,
                 Unidad::estado)
         .agruparPor(Unidad::magnitud)
         .accionPrincipal(AccionFila.editar(this::editar))
         .acciones(AccionFila.cambiarEstado(Unidad::estado, this::cambiarEstado).nombrando(Unidad::nombre))
         .nuevo("Nueva unidad", () -> Toasts.info("En la pantalla real abre el modal de unidad"))
         .sustantivo("unidad", "unidades").id(Unidad::id);
    }

    private void editar(Unidad u) {
        ModalFormulario.<String, Unidad>nuevo("Editar unidad")
            .campo(CampoFormulario.texto("nombre", "Nombre").obligatorio().valor(u.nombre()))
            .construir(v -> v.texto("nombre"))
            .guardar(n -> guardar(new Unidad(u.id(), n, u.simbolo(), u.magnitud(), u.factor(), u.estado())))
            .alGuardar(r -> recargarYResaltar(r.id()))
            .abrir();
    }

    private synchronized List<Unidad> listar() {
        return datos.stream().sorted(Comparator.comparing(Unidad::factor)).toList();
    }

    private synchronized Unidad guardar(Unidad u) {
        datos.replaceAll(d -> d.id().equals(u.id()) ? u : d);
        return u;
    }

    private Unidad cambiarEstado(Unidad u, Estado e) {
        return guardar(new Unidad(u.id(), u.nombre(), u.simbolo(), u.magnitud(), u.factor(), e));
    }
}
