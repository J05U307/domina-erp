package com.domina.erp.ui.modulos.inicio;

import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.reportes.dto.InicioAdminResponse;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.shell.PaginaMenu;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntUnaryOperator;

/**
 * Reglas puras de Inicio (sin JavaFX): saludo, qué bloques ve cada rol y con qué ancho, la acción
 * principal del encabezado, los avisos de la franja superior y los textos de KPIs y filas.
 */
final class LogicaInicio {

    private static final Locale PERU = Locale.forLanguageTag("es-PE");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    /** Filas que muestra cada lista del tablero (últimas ventas, bajo stock, …). */
    static final int FILAS = 5;

    /** Filas de cada sección de la tarjeta "Compras" (borradores y últimas confirmadas). */
    static final int FILAS_SECCION = 3;

    private LogicaInicio() {
    }

    // ===== Saludo =====

    /** "Buenos días" (5–11 h), "Buenas tardes" (12–18 h) o "Buenas noches". */
    static String saludo(LocalTime hora) {
        int h = hora.getHour();
        if (h >= 5 && h < 12) {
            return "Buenos días";
        }
        return h >= 12 && h < 19 ? "Buenas tardes" : "Buenas noches";
    }

    /** "Buenos días, Ana" (solo el primer nombre; sin nombres, solo el saludo). */
    static String saludoCompleto(LocalTime hora, String nombres) {
        String s = saludo(hora);
        if (nombres == null || nombres.isBlank()) {
            return s;
        }
        return s + ", " + nombres.trim().split("\\s+")[0];
    }

    // ===== Bloques por rol =====

    /** Tarjetas de la rejilla de Inicio. */
    enum Bloque {
        VENTAS_SEMANA, CAJAS_ABIERTAS, TOP_PRODUCTOS, BAJO_STOCK, ACCESOS,
        MI_CAJA, MIS_VENTAS,
        COMPRAS_RECIENTES,
        MOVIMIENTOS
    }

    /** Un bloque y su ancho según las columnas de la rejilla (1 a 3). */
    record Ubicacion(Bloque bloque, IntUnaryOperator ancho) {
    }

    /**
     * Bloques del rol en orden, con anchos elegidos para que ninguna fila deje hueco con 1, 2 o 3
     * columnas (lo comprueba el test con {@code CalculosDashboard.ubicar}):
     * <pre>
     * ADMINISTRADOR  3: [ventas 7 días ··][cajas] / [top ··][bajo stock] / [accesos ···]
     *                2: [ventas 7 días][cajas] / [top][bajo stock] / [accesos ··]
     *                (el gráfico se estira a la altura de las cajas; top y bajo stock tienen 5 filas)
     * CAJERO         3: [mi caja][mis ventas ··] / [accesos ···]      2: [caja][ventas] / [accesos ··]
     * COMPRAS        3: [bajo stock ··][compras] / [accesos ···]      2: [bajo ··] / [compras][accesos]
     *                ("compras" = borradores + últimas confirmadas en una tarjeta)
     * ALMACEN        3: [bajo stock ··][movimientos] / [accesos ···]  2: [bajo ··] / [movs][accesos]
     * </pre>
     */
    static List<Ubicacion> distribucion(String rol) {
        if (Roles.ADMINISTRADOR.equals(rol)) {
            return List.of(
                    new Ubicacion(Bloque.VENTAS_SEMANA, c -> c >= 3 ? 2 : 1),
                    new Ubicacion(Bloque.CAJAS_ABIERTAS, c -> 1),
                    new Ubicacion(Bloque.TOP_PRODUCTOS, c -> c >= 3 ? 2 : 1),
                    new Ubicacion(Bloque.BAJO_STOCK, c -> 1),
                    new Ubicacion(Bloque.ACCESOS, c -> c));
        }
        if (Roles.CAJERO.equals(rol)) {
            return List.of(
                    new Ubicacion(Bloque.MI_CAJA, c -> 1),
                    new Ubicacion(Bloque.MIS_VENTAS, c -> c >= 3 ? 2 : 1),
                    new Ubicacion(Bloque.ACCESOS, c -> c));
        }
        if (Roles.COMPRAS.equals(rol)) {
            return List.of(
                    new Ubicacion(Bloque.BAJO_STOCK, c -> c >= 3 ? 2 : c),
                    new Ubicacion(Bloque.COMPRAS_RECIENTES, c -> 1),
                    new Ubicacion(Bloque.ACCESOS, c -> c >= 3 ? 3 : 1));
        }
        if (Roles.ALMACEN.equals(rol)) {
            return List.of(
                    new Ubicacion(Bloque.BAJO_STOCK, c -> c >= 3 ? 2 : c),
                    new Ubicacion(Bloque.MOVIMIENTOS, c -> 1),
                    new Ubicacion(Bloque.ACCESOS, c -> c >= 3 ? 3 : 1));
        }
        return List.of(new Ubicacion(Bloque.ACCESOS, c -> c));
    }

    /** Accesos rápidos del rol (solo páginas que puede abrir). */
    static List<PaginaMenu> accesosRapidos(String rol) {
        List<PaginaMenu> base;
        if (Roles.ADMINISTRADOR.equals(rol)) {
            base = List.of(PaginaMenu.REPORTE_VENTAS, PaginaMenu.REPORTE_INVENTARIO, PaginaMenu.REPORTE_COMPRAS,
                    PaginaMenu.HISTORIAL_VENTAS);
        } else if (Roles.CAJERO.equals(rol)) {
            base = List.of(PaginaMenu.POS_VENTAS, PaginaMenu.HISTORIAL_VENTAS, PaginaMenu.CAJA_APERTURA);
        } else if (Roles.COMPRAS.equals(rol)) {
            base = List.of(PaginaMenu.COMPRAS, PaginaMenu.PROVEEDORES, PaginaMenu.INSUMOS,
                    PaginaMenu.REPORTE_COMPRAS);
        } else if (Roles.ALMACEN.equals(rol)) {
            base = List.of(PaginaMenu.MERMAS_AJUSTES, PaginaMenu.MOVIMIENTOS, PaginaMenu.INSUMOS,
                    PaginaMenu.REPORTE_INVENTARIO);
        } else {
            base = List.of();
        }
        return base.stream().filter(p -> p.visiblePara(rol)).toList();
    }

    /** Descripción corta de cada acceso rápido. */
    static String descripcionAcceso(PaginaMenu p) {
        return switch (p) {
            case REPORTE_VENTAS -> "Ganancia, horas punta y cajas";
            case REPORTE_INVENTARIO -> "Valor del stock y mermas";
            case REPORTE_COMPRAS -> "Gasto por proveedor e insumo";
            case HISTORIAL_VENTAS -> "Tickets y ventas del periodo";
            case POS_VENTAS -> "Registrar una venta nueva";
            case CAJA_APERTURA -> "Abrir, arquear y cerrar";
            case COMPRAS -> "Borradores y compras confirmadas";
            case PROVEEDORES -> "Datos y documentos";
            case INSUMOS -> "Stock y costo promedio";
            case MERMAS_AJUSTES -> "Registrar pérdidas o ajustes";
            case MOVIMIENTOS -> "Kardex de entradas y salidas";
            default -> "";
        };
    }

    /** Acción principal del encabezado según el rol. */
    enum AccionPrincipal {
        NUEVA_VENTA("Nueva venta", PaginaMenu.POS_VENTAS),
        REGISTRAR_COMPRA("Registrar compra", PaginaMenu.COMPRAS),
        MERMA_AJUSTE("Merma o ajuste", PaginaMenu.MERMAS_AJUSTES);

        final String texto;
        final PaginaMenu destino;

        AccionPrincipal(String texto, PaginaMenu destino) {
            this.texto = texto;
            this.destino = destino;
        }
    }

    /** ADMINISTRADOR y CAJERO: "Nueva venta"; COMPRAS: "Registrar compra"; ALMACEN: "Merma o ajuste". */
    static AccionPrincipal accionPrincipal(String rol) {
        if (Roles.ADMINISTRADOR.equals(rol) || Roles.CAJERO.equals(rol)) {
            return AccionPrincipal.NUEVA_VENTA;
        }
        if (Roles.COMPRAS.equals(rol)) {
            return AccionPrincipal.REGISTRAR_COMPRA;
        }
        return Roles.ALMACEN.equals(rol) ? AccionPrincipal.MERMA_AJUSTE : null;
    }

    /** Acción "Registrar compra" en la lista de bajo stock: quien puede abrir Compras. */
    static boolean puedeRegistrarCompra(String rol) {
        return PaginaMenu.COMPRAS.visiblePara(rol);
    }

    // ===== Avisos (franja superior) =====

    enum TipoAviso { CAJA_OTRO_DIA, SIN_STOCK, COMPRAS_BORRADOR }

    record Aviso(TipoAviso tipo, Tono tono, String texto, String accion) {
    }

    /** Avisos del ADMINISTRADOR: los del backend (cajas de otro día, sin stock) + compras en borrador. */
    static List<Aviso> avisosAdmin(InicioAdminResponse r) {
        List<Aviso> avisos = new ArrayList<>();
        if (r == null) {
            return avisos;
        }
        for (InicioAdminResponse.Alerta a : r.alertas() == null ? List.<InicioAdminResponse.Alerta>of() : r.alertas()) {
            if (a.tipo() == InicioAdminResponse.TipoAlerta.CAJA_ABIERTA_OTRO_DIA) {
                avisos.add(new Aviso(TipoAviso.CAJA_OTRO_DIA, Tono.ADVERTENCIA, a.mensaje()
                        + ". Ciérrala para cuadrar el día.", "Ir a caja"));
            } else if (a.tipo() == InicioAdminResponse.TipoAlerta.SIN_STOCK) {
                avisos.add(new Aviso(TipoAviso.SIN_STOCK, Tono.PELIGRO, a.mensaje()
                        + ": no se podrán vender los productos que los usan.", "Ver insumos"));
            }
        }
        avisoBorradores(r.comprasBorrador()).ifPresent(avisos::add);
        return avisos;
    }

    /** Avisos de COMPRAS y ALMACEN: sin stock y (solo COMPRAS) compras en borrador. */
    static List<Aviso> avisosInventario(long sinStock, long borradores, String rol) {
        List<Aviso> avisos = new ArrayList<>();
        if (sinStock > 0) {
            avisos.add(new Aviso(TipoAviso.SIN_STOCK, Tono.PELIGRO, textoSinStock(sinStock)
                    + (puedeRegistrarCompra(rol) ? ": conviene reponerlos cuanto antes." : "."), "Ver insumos"));
        }
        if (puedeRegistrarCompra(rol)) {
            avisoBorradores(borradores).ifPresent(avisos::add);
        }
        return avisos;
    }

    /** Aviso del CAJERO si su caja sigue abierta desde otro día. */
    static List<Aviso> avisosCajero(boolean abiertaDesdeOtroDia, String caja, LocalDateTime desde, LocalDate hoy) {
        if (!abiertaDesdeOtroDia) {
            return List.of();
        }
        String nombre = caja == null || caja.isBlank() ? "Tu caja" : "\"" + caja + "\"";
        String cuando = desde == null ? "" : " " + textoDesde(desde, hoy).replaceFirst("^Desde", "desde");
        return List.of(new Aviso(TipoAviso.CAJA_OTRO_DIA, Tono.ADVERTENCIA, nombre + " sigue abierta" + cuando
                + ". Ciérrala y vuelve a abrirla para empezar el día.", "Ir a caja"));
    }

    private static java.util.Optional<Aviso> avisoBorradores(long n) {
        if (n <= 0) {
            return java.util.Optional.empty();
        }
        String texto = n == 1 ? "Hay 1 compra en borrador sin confirmar" : "Hay " + n + " compras en borrador sin confirmar";
        return java.util.Optional.of(new Aviso(TipoAviso.COMPRAS_BORRADOR, Tono.INFO,
                texto + ": el stock no sube hasta confirmarlas.", "Ver borradores"));
    }

    /** "1 insumo está sin stock" / "3 insumos están sin stock". */
    static String textoSinStock(long n) {
        return n == 1 ? "1 insumo está sin stock" : n + " insumos están sin stock";
    }

    // ===== KPIs =====

    /** "↑ 12.5 % vs. ayer", "↓ 3 % vs. ayer", "Igual que ayer"; sin ventas ayer: "Ayer no hubo ventas". */
    static String textoVariacion(BigDecimal pct) {
        if (pct == null) {
            return "Ayer no hubo ventas";
        }
        BigDecimal r = pct.setScale(1, RoundingMode.HALF_UP);
        if (r.signum() == 0) {
            return "Igual que ayer";
        }
        String num = r.abs().stripTrailingZeros().toPlainString();
        return (r.signum() > 0 ? "↑ " : "↓ ") + num + " % vs. ayer";
    }

    /** Verde si sube, rojo si baja, neutro si igual o sin referencia. */
    static Tono tonoVariacion(BigDecimal pct) {
        if (pct == null) {
            return Tono.NEUTRO;
        }
        int s = pct.setScale(1, RoundingMode.HALF_UP).signum();
        return s > 0 ? Tono.EXITO : s < 0 ? Tono.PELIGRO : Tono.NEUTRO;
    }

    /** Total ÷ cantidad con 2 decimales (0 sin ventas). */
    static BigDecimal ticketPromedio(BigDecimal total, long cantidad) {
        if (total == null || cantidad <= 0) {
            return BigDecimal.ZERO;
        }
        return total.divide(BigDecimal.valueOf(cantidad), 2, RoundingMode.HALF_UP);
    }

    /** Ayuda del KPI Ganancia: "Margen 42 %" y, si hay costo estimado, "· estimada". */
    static String ayudaGanancia(BigDecimal ganancia, BigDecimal total, boolean estimada) {
        String margen = total == null || total.signum() == 0 || ganancia == null ? ""
                : "Margen " + ganancia.multiply(BigDecimal.valueOf(100))
                        .divide(total, 0, RoundingMode.HALF_UP).toPlainString() + " %";
        if (estimada) {
            return margen.isEmpty() ? "Estimada con el costo promedio" : margen + " · estimada";
        }
        return margen;
    }

    /** Ayuda del KPI N.º de ventas del CAJERO / ADMINISTRADOR. */
    static String ayudaVentas(long cantidad) {
        return cantidad <= 0 ? "Aún no hay ventas hoy" : cantidad == 1 ? "1 ticket emitido" : cantidad + " tickets emitidos";
    }

    // ===== Textos de filas =====

    /** Etiquetas del gráfico de 7 días: "Lun 16", …, "Hoy". */
    static List<String> etiquetasDias(List<LocalDate> fechas, LocalDate hoy) {
        List<String> r = new ArrayList<>();
        for (LocalDate f : fechas) {
            if (f.equals(hoy)) {
                r.add("Hoy");
            } else {
                String d = f.getDayOfWeek().getDisplayName(TextStyle.SHORT, PERU).replace(".", "");
                r.add(Character.toUpperCase(d.charAt(0)) + d.substring(1) + " " + f.getDayOfMonth());
            }
        }
        return r;
    }

    /** "Desde las 08:15" si es de hoy; "Desde el lun 16 a las 08:15" si es de otro día. */
    static String textoDesde(LocalDateTime desde, LocalDate hoy) {
        if (desde == null) {
            return "";
        }
        String hora = HORA.format(desde);
        if (hoy != null && desde.toLocalDate().equals(hoy)) {
            return "Desde las " + hora;
        }
        String d = desde.getDayOfWeek().getDisplayName(TextStyle.SHORT, PERU).replace(".", "");
        return "Desde el " + d + " " + desde.getDayOfMonth() + " a las " + hora;
    }

    /** Título y nota de la tarjeta de más vendidos (de hoy o, sin ventas hoy, de 7 días). */
    static String subtituloTop(boolean deSieteDias) {
        return deSieteDias ? "Últimos 7 días · hoy aún no hay ventas" : "Hoy, por unidades vendidas";
    }

    /** "Ver los 12" (o "Ver todos" si caben en la lista). */
    static String textoVerTodos(long total) {
        return total > FILAS ? "Ver los " + total : "Ver todos";
    }

    /** Insumos sin existencias (stock ≤ 0) dentro de la lista dada. */
    static long contarSinStock(List<InsumoResponse> insumos) {
        return insumos.stream()
                .filter(i -> i.stockActual() == null || i.stockActual().signum() <= 0)
                .count();
    }

    /** Suma del efectivo esperado en las cajas abiertas. */
    static BigDecimal totalEsperado(List<InicioAdminResponse.CajaAbierta> cajas) {
        return cajas.stream().map(InicioAdminResponse.CajaAbierta::esperado)
                .filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Proporción 0–1 de un valor respecto del mayor (para barras de ranking). */
    static double proporcion(BigDecimal valor, BigDecimal maximo) {
        if (valor == null || maximo == null || maximo.signum() <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(1, valor.doubleValue() / maximo.doubleValue()));
    }
}
