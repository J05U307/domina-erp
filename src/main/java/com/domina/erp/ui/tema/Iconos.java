package com.domina.erp.ui.tema;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.material2.Material2OutlinedMZ;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Íconos de la aplicación con nombre en español. Así "editar" es el mismo
 * ícono en toda la app. Ninguna otra clase usa {@code Feather.X} directamente.
 *
 * <pre>{@code
 * FontIcon i = Iconos.crear(Iconos.EDITAR, Tokens.ICONO_SM);
 * }</pre>
 */
public final class Iconos {

    // Acciones
    public static final Ikon MAS = Feather.PLUS;
    public static final Ikon MENOS = Feather.MINUS;
    public static final Ikon EDITAR = Feather.EDIT_2;
    public static final Ikon ELIMINAR = Feather.TRASH_2;
    public static final Ikon BUSCAR = Feather.SEARCH;
    public static final Ikon CERRAR = Feather.X;
    public static final Ikon MAS_OPCIONES = Feather.MORE_HORIZONTAL;
    public static final Ikon FILTRO = Feather.FILTER;
    public static final Ikon REFRESCAR = Feather.REFRESH_CW;
    public static final Ikon EXPORTAR = Feather.DOWNLOAD;
    public static final Ikon IMPRIMIR = Feather.PRINTER;
    public static final Ikon GUARDAR = Feather.SAVE;
    public static final Ikon OJO = Feather.EYE;
    public static final Ikon OJO_CERRADO = Feather.EYE_OFF;
    public static final Ikon DESHACER = Feather.ROTATE_CCW;
    public static final Ikon ACTIVAR = Feather.TOGGLE_RIGHT;
    public static final Ikon DESACTIVAR = Feather.TOGGLE_LEFT;
    public static final Ikon LLAVE = Feather.KEY;
    public static final Ikon SALIR = Feather.LOG_OUT;
    public static final Ikon CHECK = Feather.CHECK;
    public static final Ikon IMAGEN = Feather.IMAGE;
    public static final Ikon COMANDO = Feather.COMMAND;
    public static final Ikon RELOJ = Feather.CLOCK;

    // Archivos y documentos (VisorDocumento, CampoArchivo)
    public static final Ikon ARCHIVO = Feather.FILE;
    public static final Ikon PDF = Feather.FILE_TEXT;
    public static final Ikon ADJUNTO = Feather.PAPERCLIP;
    public static final Ikon SUBIR = Feather.UPLOAD_CLOUD;
    public static final Ikon ABRIR_EXTERNO = Feather.EXTERNAL_LINK;
    public static final Ikon ZOOM_MAS = Feather.ZOOM_IN;
    public static final Ikon ZOOM_MENOS = Feather.ZOOM_OUT;
    public static final Ikon AJUSTAR = Feather.MAXIMIZE;

    // Estados y avisos
    public static final Ikon ALERTA = Feather.ALERT_TRIANGLE;
    public static final Ikon EXITO = Feather.CHECK_CIRCLE;
    public static final Ikon ERROR = Feather.X_CIRCLE;
    public static final Ikon INFO = Feather.INFO;
    public static final Ikon BLOQUEADO = Feather.LOCK;

    // Navegación
    public static final Ikon FLECHA_IZQ = Feather.CHEVRON_LEFT;
    public static final Ikon FLECHA_DER = Feather.CHEVRON_RIGHT;
    public static final Ikon CHEVRON_ABAJO = Feather.CHEVRON_DOWN;
    public static final Ikon CHEVRON_ARRIBA = Feather.CHEVRON_UP;
    public static final Ikon COLAPSAR = Feather.CHEVRONS_LEFT;
    public static final Ikon EXPANDIR = Feather.CHEVRONS_RIGHT;
    public static final Ikon CALENDARIO = Feather.CALENDAR;
    public static final Ikon SOL = Feather.SUN;
    public static final Ikon LUNA = Feather.MOON;
    public static final Ikon ENTRADA = Feather.ARROW_DOWN_LEFT;
    public static final Ikon SALIDA = Feather.ARROW_UP_RIGHT;

    // Personas y pagos
    public static final Ikon USUARIO = Feather.USER;
    public static final Ikon EMPRESA = Feather.BRIEFCASE;
    public static final Ikon EFECTIVO = Feather.DOLLAR_SIGN;
    public static final Ikon TARJETA = Feather.CREDIT_CARD;
    public static final Ikon DIGITAL = Feather.SMARTPHONE;
    public static final Ikon OTRO_PAGO = Feather.HASH;

    // Categorías del punto de venta (sin fotos: un ícono por tipo de categoría)
    public static final Ikon CATEGORIA_CALIENTE = Feather.COFFEE;
    public static final Ikon CATEGORIA_FRIA = Feather.DROPLET;
    public static final Ikon CATEGORIA_DULCE = Feather.GIFT;
    public static final Ikon CATEGORIA_EMPAQUETADO = Feather.PACKAGE;
    public static final Ikon CATEGORIA_COMIDA = Feather.SUN;

    // Páginas del menú (doc 12 · 02 §7)
    public static final Ikon INICIO = Feather.HOME;
    public static final Ikon POS = Feather.SHOPPING_CART;
    public static final Ikon HISTORIAL = Feather.FILE_TEXT;
    /** Ticket de venta (recibo). */
    public static final Ikon TICKET = Material2OutlinedMZ.RECEIPT;
    public static final Ikon CAJA = Feather.DOLLAR_SIGN;
    public static final Ikon MOVIMIENTOS_CAJA = Feather.LIST;
    public static final Ikon CATEGORIA = Feather.TAG;
    public static final Ikon PRODUCTO = Feather.COFFEE;
    public static final Ikon RECETA = Feather.BOOK_OPEN;
    public static final Ikon INSUMO = Feather.PACKAGE;
    public static final Ikon UNIDAD = Feather.SLIDERS;
    public static final Ikon KARDEX = Feather.REPEAT;
    public static final Ikon MERMA = Feather.TRENDING_DOWN;
    public static final Ikon PROVEEDOR = Feather.TRUCK;
    public static final Ikon COMPRA = Feather.SHOPPING_BAG;
    public static final Ikon CLIENTE = Feather.USERS;
    public static final Ikon REPORTE = Feather.BAR_CHART_2;
    public static final Ikon REPORTE_INVENTARIO = Feather.PIE_CHART;
    public static final Ikon REPORTE_COMPRAS = Feather.TRENDING_UP;
    public static final Ikon ROL = Feather.SHIELD;
    public static final Ikon MEDIO_PAGO = Feather.CREDIT_CARD;
    public static final Ikon CONFIGURACION = Feather.SETTINGS;

    // Módulos del menú (sidebar colapsado y breadcrumb)
    public static final Ikon MODULO_VENTAS = Feather.SHOPPING_CART;
    public static final Ikon MODULO_CAJA = Feather.INBOX;
    public static final Ikon MODULO_CATALOGO = Feather.GRID;
    public static final Ikon MODULO_INVENTARIO = Feather.PACKAGE;
    public static final Ikon MODULO_COMPRAS = Feather.SHOPPING_BAG;
    public static final Ikon MODULO_CLIENTES = Feather.USERS;
    public static final Ikon MODULO_REPORTES = Feather.BAR_CHART_2;
    public static final Ikon MODULO_SEGURIDAD = Feather.SHIELD;
    public static final Ikon MODULO_CONFIGURACION = Feather.SETTINGS;
    public static final Ikon MENU_LATERAL = Feather.SIDEBAR;

    private Iconos() {
    }

    /** Crea el ícono con la clase CSS {@code dm-icono}; su color hereda el del texto. */
    public static FontIcon crear(Ikon icono, int tamano) {
        FontIcon f = new FontIcon(icono);
        f.setIconSize(tamano);
        f.getStyleClass().add("dm-icono");
        return f;
    }

    public static FontIcon crear(Ikon icono) {
        return crear(icono, Tokens.ICONO_SM);
    }
}
