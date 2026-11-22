package com.domina.erp.ui.galeria;

import com.domina.erp.shared.archivos.ReglasArchivos;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.bloques.Formulario;
import com.domina.erp.ui.componentes.bloques.Tarjeta;
import com.domina.erp.ui.componentes.entradas.CampoArchivo;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.componentes.overlays.VisorDocumento;
import com.domina.erp.ui.tema.Iconos;
import javafx.scene.Node;
import javafx.scene.layout.Region;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Sección "Documentos y archivos" de la Galería: {@link CampoArchivo} (vacío,
 * con imagen, con PDF, solo lectura y dentro de un formulario) y
 * {@link VisorDocumento} con una boleta PNG y una factura PDF generadas al vuelo
 * ({@link MuestrasDocumentos}).
 */
final class SeccionDocumentos {

    private static final Logger log = LoggerFactory.getLogger(SeccionDocumentos.class);
    private static final double ANCHO = 520;

    private SeccionDocumentos() {
    }

    static SeccionGaleria crear() {
        SeccionGaleria s = SeccionGaleria.nueva("documentos", "Documentos y archivos",
                "CampoArchivo para adjuntar un comprobante (elegir o arrastrar, miniatura, Ver/Cambiar/Quitar) y "
                        + "VisorDocumento: PDF o imagen con zoom (Ctrl+rueda), arrastre, páginas y panel de datos.");
        s.subtitulo("CampoArchivo");
        s.fila("Vacío", ancho(new CampoArchivo().nodo()));
        CampoArchivo conImagen = new CampoArchivo().alVer(SeccionDocumentos::datosBoleta);
        CampoArchivo conPdf = new CampoArchivo().alVer(SeccionDocumentos::datosFactura);
        CampoArchivo lectura = new CampoArchivo().soloLectura(true);
        CampoArchivo limite = new CampoArchivo().reglas(new ReglasArchivos(1024));
        s.fila("Con imagen", ancho(conImagen.nodo()));
        s.fila("Con PDF", ancho(conPdf.nodo()));
        s.fila("Solo lectura", ancho(lectura.nodo()));
        s.fila("Máximo 1 KB", ancho(limite.nodo()));
        Formulario f = Formulario.nuevo().columnas(1);
        f.agregar(CampoFormulario.texto("numero", "N.º de comprobante").placeholder("F001-00123"),
                CampoFormulario.de("comprobante", "Comprobante", new CampoArchivo()).obligatorio()
                        .ayuda("Foto o PDF de la factura del proveedor"));
        Boton validar = Boton.secundario("Validar").alPulsar(() -> {
            if (f.validar()) {
                Toasts.exito("Formulario válido");
            }
        });
        s.bloque("En un formulario", ancho(new Tarjeta(f.nodo(), validar)));
        try {
            conImagen.seleccionar(MuestrasDocumentos.png());
            conPdf.seleccionar(MuestrasDocumentos.pdf());
            lectura.seleccionar(MuestrasDocumentos.pdf());
            limite.seleccionar(MuestrasDocumentos.png());   // muestra el error de tamaño
        } catch (IOException e) {
            log.warn("No se pudieron generar las muestras de documentos", e);
        }

        s.subtitulo("VisorDocumento");
        s.fila("Abrir",
                Boton.secundario("Ver boleta (PNG)", Iconos.IMAGEN).alPulsar(SeccionDocumentos::abrirBoleta),
                Boton.secundario("Ver factura (PDF, 2 páginas)", Iconos.PDF).alPulsar(SeccionDocumentos::abrirFactura),
                Boton.secundario("Archivo inexistente", Iconos.ALERTA).alPulsar(() ->
                        VisorDocumento.de(Path.of("no-existe", "factura.pdf")).abrir()));
        return s;
    }

    static void abrirBoleta() {
        try {
            datosBoleta(VisorDocumento.de(MuestrasDocumentos.png())).abrir();
        } catch (IOException e) {
            Toasts.error("No se pudo generar la boleta de ejemplo");
        }
    }

    static void abrirFactura() {
        try {
            datosFactura(VisorDocumento.de(MuestrasDocumentos.pdf())).abrir();
        } catch (IOException e) {
            Toasts.error("No se pudo generar la factura de ejemplo");
        }
    }

    private static VisorDocumento datosBoleta(VisorDocumento v) {
        return v.subtitulo("Compra N.º 0012 · comprobante del proveedor")
                .estado("Confirmada", Tono.EXITO)
                .dato(Iconos.PROVEEDOR, "Proveedor", "Distribuidora Lácteos SAC")
                .dato(Iconos.CALENDARIO, "Fecha", "17/11/2026")
                .dato(Iconos.HISTORIAL, "Comprobante", "Boleta B001-2045")
                .dato(Iconos.EFECTIVO, "Total", "S/ 186.00");
    }

    private static VisorDocumento datosFactura(VisorDocumento v) {
        return v.subtitulo("Compra N.º 0013")
                .estado("Borrador", Tono.ADVERTENCIA)
                .dato(Iconos.PROVEEDOR, "Proveedor", "Distribuidora Lácteos SAC")
                .dato(Iconos.HISTORIAL, "Comprobante", "Factura F001-00123")
                .dato(Iconos.EFECTIVO, "Total", "S/ 172.50");
    }

    private static Node ancho(Region nodo) {
        nodo.setPrefWidth(ANCHO);
        nodo.setMaxWidth(ANCHO);
        return nodo;
    }

    private static Node ancho(Node nodo) {
        return nodo instanceof Region r ? ancho(r) : nodo;
    }
}
