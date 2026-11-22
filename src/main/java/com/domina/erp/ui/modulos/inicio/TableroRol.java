package com.domina.erp.ui.modulos.inicio;

import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.TarjetaKpi;
import com.domina.erp.ui.infra.Navegador;
import com.domina.erp.ui.infra.Tarea;
import com.domina.erp.ui.modulos.inicio.LogicaInicio.Aviso;
import com.domina.erp.ui.modulos.inicio.LogicaInicio.Bloque;
import com.domina.erp.ui.modulos.reportes.FilaKpisVentas;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.ui.componentes.basicos.Badge;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.Tamano;
import com.domina.erp.ui.componentes.bloques.BarraStock;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.modulos.compras.AbrirCompra;
import com.domina.erp.ui.shell.FiltroInicial;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import org.kordamp.ikonli.Ikon;

import java.util.ArrayList;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Parte de Inicio de un rol: su fila de KPIs, sus tarjetas (por {@link Bloque}) y la carga de
 * datos. {@link PantallaInicio} las ubica en la rejilla según {@link LogicaInicio#distribucion}.
 */
abstract class TableroRol {

    /** Ancho mínimo de un KPI de Inicio. */
    static final double ANCHO_KPI = 220;

    /** Lo que el tablero necesita de la pantalla. */
    record Contexto(Navegador navegador, Consumer<Tarea<?>> registrar, Consumer<List<Aviso>> avisos,
                    Runnable actualizado) {
    }

    protected final Contexto ctx;
    private final FilaKpisVentas kpis = new FilaKpisVentas(ANCHO_KPI);
    private final Map<Bloque, TarjetaInicio> tarjetas = new EnumMap<>(Bloque.class);
    private final TarjetaInicio accesos = new TarjetaInicio("Accesos rápidos");
    private boolean cargadoUnaVez;

    /** Crea el tablero con los accesos rápidos del rol (la subclase arma KPIs y tarjetas). */
    TableroRol(Contexto ctx, String rol, String subtituloAccesos) {
        this.ctx = ctx;
        accesos.subtitulo(subtituloAccesos);
        accesos.contenido(PiezasInicio.accesos(LogicaInicio.accesosRapidos(rol), this::ir));
    }

    final FilaKpisVentas kpis() {
        return kpis;
    }

    final TarjetaInicio tarjeta(Bloque b) {
        return b == Bloque.ACCESOS ? accesos : tarjetas.get(b);
    }

    /** Carga (o recarga) los datos. La primera vez muestra esqueletos; luego actualiza en sitio. */
    final void cargar() {
        boolean primera = !cargadoUnaVez;
        cargadoUnaVez = true;
        if (primera) {
            tarjetas.values().forEach(t -> t.cargando(4));
        }
        leer(primera);
    }

    protected abstract void leer(boolean primeraVez);

    protected final TarjetaKpi kpi(String titulo, Ikon icono, Tono tono) {
        return kpis.agregar(new TarjetaKpi(titulo, icono, tono));
    }

    protected final TarjetaInicio bloque(Bloque b, String titulo) {
        TarjetaInicio t = new TarjetaInicio(titulo);
        tarjetas.put(b, t);
        return t;
    }

    protected final void ir(PaginaMenu p) {
        ctx.navegador().ir(p);
    }

    protected final void ir(PaginaMenu p, Object parametro) {
        ctx.navegador().ir(p, parametro);
    }

    /** Al fallar la carga: KPIs en "—" y cada tarjeta con el aviso de error. */
    protected final void pintarError(List<TarjetaKpi> indicadores) {
        indicadores.forEach(k -> {
            k.setTexto("—");
            k.setAyuda(null);
        });
        tarjetas.values().forEach(TarjetaInicio::error);
        ctx.avisos().accept(List.of());
    }
    /**
     * Lista "Insumos por reponer" (COMPRAS y ALMACEN): nombre, mínimo, {@link BarraStock} y, si el
     * rol puede comprar, "Registrar compra" (abre una compra nueva con el insumo). Pie: "Ver todos".
     */
    protected final void pintarBajoStock(TarjetaInicio t, long total, List<InsumoResponse> primeros, boolean comprar) {
        if (total == 0 || primeros.isEmpty()) {
            t.derecha();
            t.subtitulo(null);
            t.pie(null);
            t.vacio(Iconos.EXITO, "Todo en orden", "Ningún insumo está por debajo de su mínimo.", null);
            return;
        }
        t.derecha(Badge.de(String.valueOf(total), Tono.ADVERTENCIA));
        t.subtitulo("Stock actual frente al mínimo");
        List<Node> filas = new ArrayList<>();
        for (InsumoResponse i : primeros.stream().limit(LogicaInicio.FILAS).toList()) {
            String unidad = i.unidadBase() == null ? "" : i.unidadBase().simbolo();
            BarraStock barra = new BarraStock();
            barra.mostrar(i.stockActual(), i.stockMinimo(), unidad, true);
            HBox derecha = new HBox(Tokens.ESPACIO_MD, barra);
            derecha.setAlignment(Pos.CENTER_RIGHT);
            if (comprar) {
                derecha.getChildren().add(Boton.secundario("Registrar compra", Iconos.COMPRA).tamano(Tamano.SM)
                        .alPulsar(() -> ir(PaginaMenu.COMPRAS, AbrirCompra.conInsumo(i))));
            }
            filas.add(PiezasInicio.fila(null, i.nombre(), "Mínimo " + Formato.cantidad(i.stockMinimo(), unidad),
                    derecha, null));
        }
        t.filas(filas);
        t.pie(total > LogicaInicio.FILAS ? "Y " + (total - LogicaInicio.FILAS) + " más" : null,
                PiezasInicio.enlace(LogicaInicio.textoVerTodos(total),
                        () -> ir(PaginaMenu.INSUMOS, FiltroInicial.bajoStock())));
    }
}
