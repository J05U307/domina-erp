package com.domina.erp.ui.galeria.ejemplos;

import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.bloques.Formulario;
import com.domina.erp.ui.componentes.bloques.Valores;
import com.domina.erp.ui.componentes.entradas.ComboBuscable;
import com.domina.erp.ui.componentes.tabla.OrigenLocal;
import com.domina.erp.ui.componentes.tabla.TablaDatos;
import com.domina.erp.ui.comun.menu.PaginaMenu;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.plantillas.PantallaOperacion;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** {@code PantallaOperacion} al estilo de Mermas y ajustes: vista previa del stock en vivo. */
public class EjemploOperacion extends PantallaOperacion<EjemploOperacion.Movimiento> {

    public enum Tipo { MERMA, AJUSTE_POSITIVO, AJUSTE_NEGATIVO }

    public record Insumo(String nombre, String unidad, BigDecimal stock, BigDecimal minimo) { }

    public record Movimiento(Insumo insumo, Tipo tipo, BigDecimal cantidad, String motivo) { }

    private final List<Insumo> insumos = List.of(new Insumo("Leche entera", "L", new BigDecimal("12.5"), BigDecimal.TEN),
            new Insumo("Café en grano", "kg", new BigDecimal("1.2"), new BigDecimal("2")));
    private final List<Movimiento> movimientos = new CopyOnWriteArrayList<>();
    private TablaDatos<Movimiento> ultimos;

    @Override public PaginaMenu pagina() { return PaginaMenu.MERMAS_AJUSTES; }

    @Override protected String textoAccion() { return "Registrar"; }

    @Override protected String tituloZonaInferior() { return "Últimos movimientos"; }

    @Override
    protected void campos(Formulario f) {
        f.agregar(CampoFormulario.combo("insumo", "Insumo", new ComboBuscable<Insumo>().texto(Insumo::nombre)
                        .subtexto(Insumo::unidad).items(insumos)).obligatorio(),
                CampoFormulario.segmentado("tipo", "Tipo", Tipo.class).valor(Tipo.MERMA),
                CampoFormulario.cantidad("cantidad", "Cantidad").obligatorio().ayuda("Prueba más que el stock"),
                CampoFormulario.texto("motivo", "Motivo").obligatorio().placeholder("Se cortó, se derramó…"));
    }

    @Override
    protected Node vistaPrevia(Valores v) {
        Insumo i = v.objeto("insumo");
        if (i == null) {
            return null;
        }
        BigDecimal fin = stock(i).add(cambio(v));
        Label lblFin = new Label("Stock final: " + Formato.cantidad(fin, i.unidad()));
        lblFin.getStyleClass().addAll("texto-subtitulo", fin.compareTo(i.minimo()) < 0 ? "texto-peligro" : "texto-exito");
        return new VBox(8, new Label("Stock actual: " + Formato.cantidad(stock(i), i.unidad())),
                new Label("Cambio: " + Formato.cantidad(cambio(v), i.unidad())), lblFin);
    }

    @Override
    protected Movimiento ejecutar(Valores v) throws InterruptedException {
        Thread.sleep(400);   // simula la llamada al Controller
        if (stock(v.objeto("insumo")).add(cambio(v)).signum() < 0) {
            throw new ValidacionException(List.of(new DetalleError("cantidad", "No hay stock suficiente")));
        }
        Movimiento m = new Movimiento(v.objeto("insumo"), v.enumeracion("tipo"), cambio(v), v.texto("motivo"));
        movimientos.add(0, m);
        return m;
    }

    @Override
    protected void alTerminar(Movimiento m) {
        ultimos.recargar();
        super.alTerminar(m);   // toast de éxito + reiniciar el formulario
    }

    @Override
    protected Node zonaInferior() {
        ultimos = TablaDatos.<Movimiento>nueva().sustantivo("movimiento", "movimientos")
                .columnas(c -> c.texto("Insumo", m -> m.insumo().nombre()).principal().badge("Tipo", Movimiento::tipo)
                        .cantidad("Cambio", Movimiento::cantidad).texto("Motivo", Movimiento::motivo))
                .origen(OrigenLocal.de(() -> List.copyOf(movimientos)))
                .vacio("Sin movimientos", "Registra el primero con el formulario.", null).conectar();
        return ultimos.nodo();
    }

    private BigDecimal stock(Insumo i) {   // stock inicial + movimientos registrados
        return movimientos.stream().filter(m -> m.insumo() == i).map(Movimiento::cantidad).reduce(i.stock(), BigDecimal::add);
    }

    private static BigDecimal cambio(Valores v) {
        BigDecimal c = v.decimal("cantidad") == null ? BigDecimal.ZERO : v.decimal("cantidad");
        return v.enumeracion("tipo") == Tipo.AJUSTE_POSITIVO ? c : c.negate();
    }
}
