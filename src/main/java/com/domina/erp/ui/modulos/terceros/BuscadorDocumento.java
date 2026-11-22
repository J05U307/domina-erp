package com.domina.erp.ui.modulos.terceros;

import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.terceros.consulta.ConsultaDocumentoController;
import com.domina.erp.terceros.consulta.dominio.DatosEmpresa;
import com.domina.erp.terceros.consulta.dominio.DatosPersona;
import com.domina.erp.terceros.entity.TipoDocumento;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.entradas.CampoTexto;
import com.domina.erp.ui.componentes.entradas.Entrada;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.infra.Errores;
import com.domina.erp.ui.infra.Tarea;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.tema.Iconos;
import javafx.animation.PauseTransition;
import javafx.beans.property.ObjectProperty;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.util.Duration;

import java.util.function.Consumer;

/**
 * Número de documento con ayuda de RENIEC/SUNAT (Factiliza), reutilizable por clientes y proveedores.
 * Es un campo de texto con un botón "Buscar" al lado; además busca solo cuando el número llega a 8 dígitos
 * (DNI) u 11 (RUC) según el tipo elegido, una vez por número y con un pequeño debounce.
 *
 * <p>La consulta es solo una ayuda: sin token, sin red o sin resultado el campo sigue siendo un texto
 * normal y el formulario se guarda a mano sin ningún bloqueo. Quien lo usa decide qué rellenar con
 * {@link #alPersona} y {@link #alEmpresa}; este componente muestra la línea de ayuda y los errores.
 */
final class BuscadorDocumento implements Entrada<String> {

    private static final Duration DEBOUNCE = Duration.millis(450);

    private final ConsultaDocumentoController consulta;
    private final CampoFormulario<TipoDocumento> tipo;
    private final CampoTexto texto = new CampoTexto();
    private final Boton boton = Boton.icono(Iconos.BUSCAR, LogicaTerceros.TOOLTIP_BUSCAR);
    private final HBox caja = new HBox(8, texto.nodo(), boton);
    private final PauseTransition espera = new PauseTransition(DEBOUNCE);
    private final CampoFormulario<String> campo;

    private Consumer<DatosPersona> alPersona = p -> { };
    private Consumer<DatosEmpresa> alEmpresa = e -> { };
    private boolean disponible;
    private boolean bloqueado;
    private String ultimaClave;
    private String claveEnCurso;
    private Tarea<?> tarea;

    private BuscadorDocumento(ConsultaDocumentoController consulta, CampoFormulario<TipoDocumento> tipo,
                              String clave, String etiqueta) {
        this.consulta = consulta;
        this.tipo = tipo;
        caja.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(texto.nodo(), Priority.ALWAYS);
        texto.maxCaracteres(20);
        campo = CampoFormulario.de(clave, etiqueta, this);
        boton.setDisable(true);
        boton.setOnAction(e -> buscar(true));
        espera.setOnFinished(e -> buscar(false));
        texto.valorProperty().addListener((o, a, b) -> alCambiarNumero());
        tipo.entrada().valorProperty().addListener((o, a, b) -> alCambiarNumero());
        // Se consulta la disponibilidad una vez (sin bloquear la UI); mientras tanto el botón queda apagado.
        Tareas.ejecutar(consulta::disponible, ok -> {
            disponible = Boolean.TRUE.equals(ok);
            refrescarBoton();
        }, e -> refrescarBoton());
    }

    /** Crea el buscador y su campo de formulario ({@link #campo()}). */
    static BuscadorDocumento crear(ConsultaDocumentoController consulta, CampoFormulario<TipoDocumento> tipo,
                                   String clave, String etiqueta) {
        return new BuscadorDocumento(consulta, tipo, clave, etiqueta);
    }

    CampoFormulario<String> campo() {
        return campo;
    }

    BuscadorDocumento alPersona(Consumer<DatosPersona> accion) {
        this.alPersona = accion;
        return this;
    }

    BuscadorDocumento alEmpresa(Consumer<DatosEmpresa> accion) {
        this.alEmpresa = accion;
        return this;
    }

    // ===== Disparo =====

    private void alCambiarNumero() {
        espera.stop();
        String clave = LogicaTerceros.claveConsulta(tipo.getValor(), texto.getValor());
        if (ultimaClave != null && !ultimaClave.equals(clave)) {
            campo.ayuda(null);
        }
        // Solo si el usuario está escribiendo/eligiendo (no al cargar el valor de un registro existente).
        boolean interactuando = texto.nodo().isFocusWithin() || tipo.entrada().nodo().isFocusWithin();
        if (interactuando && corregirTipo(false)) {
            return; // el cambio de tipo vuelve a entrar aquí con el tipo ya corregido
        }
        if (disponible && !bloqueado && interactuando
                && LogicaTerceros.debeBuscarAuto(tipo.getValor(), texto.getValor(), ultimaClave)) {
            espera.playFromStart();
        }
        refrescarBoton();
    }

    /** Ajusta el tipo al número escrito (RUC de 11 dígitos; DNI de 8 solo en manual). {@code true} si lo cambió. */
    private boolean corregirTipo(boolean manual) {
        TipoDocumento sugerido = LogicaTerceros.tipoSugerido(tipo.getValor(), texto.getValor(), manual);
        if (sugerido != tipo.getValor()) {
            tipo.setValor(sugerido);
            return true;
        }
        return false;
    }

    private void buscar(boolean manual) {
        if (!disponible || bloqueado) {
            return;
        }
        if (manual) {
            corregirTipo(true);
        }
        TipoDocumento t = tipo.getValor();
        String numero = texto.getValor();
        if (!LogicaTerceros.consultable(t, numero)) {
            if (manual) {
                campo.mostrarError(t == TipoDocumento.RUC ? "Ingresa un RUC de 11 dígitos para buscar"
                        : t == TipoDocumento.DNI ? "Ingresa un DNI de 8 dígitos para buscar"
                        : "Elige DNI o RUC para buscar en RENIEC/SUNAT");
            }
            return;
        }
        String n = numero.trim();
        String clave = LogicaTerceros.claveConsulta(t, n);
        if (!manual && clave.equals(ultimaClave)) {
            return;
        }
        if (tarea != null) {
            tarea.cancelar();
        }
        claveEnCurso = clave;
        campo.ayuda(null);
        campo.limpiarError();
        boolean esDni = t == TipoDocumento.DNI;
        Tarea<Object> actual = Tareas.ejecutar(
                () -> esDni ? (Object) consulta.consultarDni(n) : consulta.consultarRuc(n),
                r -> alTerminar(clave, r), e -> alFallar(clave, e));
        tarea = actual;
        boton.vincularCarga(actual.enCursoProperty());
    }

    private void alTerminar(String clave, Object resultado) {
        if (!clave.equals(claveEnCurso)) {
            return;
        }
        ultimaClave = clave;
        if (resultado instanceof DatosPersona p) {
            campo.ayuda(LogicaTerceros.AYUDA_RENIEC, Tono.NEUTRO);
            alPersona.accept(p);
        } else if (resultado instanceof DatosEmpresa e) {
            boolean aviso = LogicaTerceros.advertenciaSunat(e.estado(), e.condicion());
            campo.ayuda(LogicaTerceros.ayudaSunat(e.estado(), e.condicion()), aviso ? Tono.ADVERTENCIA : Tono.EXITO);
            alEmpresa.accept(e);
        }
    }

    private void alFallar(String clave, Throwable error) {
        if (!clave.equals(claveEnCurso)) {
            return;
        }
        ultimaClave = clave;
        Throwable real = Tareas.desenvolver(error);
        if (real instanceof NegocioException ne) {
            if (LogicaTerceros.CODIGO_NO_DISPONIBLE.equals(ne.getCodigo())) {
                Toasts.advertencia(ne.getMessage());
                return;
            }
            if (LogicaTerceros.CODIGO_NO_ENCONTRADO.equals(ne.getCodigo()) || "VALIDACION".equals(ne.getCodigo())) {
                campo.mostrarError(ne.getMessage());
                return;
            }
        }
        Errores.mostrar(real);
    }

    private void refrescarBoton() {
        boton.setDisable(!disponible || bloqueado);
        boton.getTooltip().setText(disponible ? LogicaTerceros.TOOLTIP_BUSCAR : LogicaTerceros.TOOLTIP_NO_CONFIGURADA);
    }

    // ===== Entrada =====

    @Override
    public ObjectProperty<String> valorProperty() {
        return texto.valorProperty();
    }

    @Override
    public void setError(boolean conError) {
        texto.setError(conError);
    }

    @Override
    public void setDeshabilitada(boolean deshabilitada) {
        bloqueado = deshabilitada;
        texto.setDeshabilitada(deshabilitada);
        refrescarBoton();
    }

    @Override
    public void enfocar() {
        texto.enfocar();
    }

    @Override
    public Node nodo() {
        return caja;
    }
}
