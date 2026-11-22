package com.domina.erp.demo;

import com.domina.erp.demo.DatosCafeteria.UsuarioDemo;
import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Optional;

/**
 * Cargador de datos de demostración de la cafetería (ejecución manual con {@code --datos-demo}).
 *
 * <ul>
 *   <li>Requiere el administrador creado en la configuración inicial; las operaciones se hacen con
 *       sesiones internas de cada usuario (ventas: Josue y el administrador; compras: Luis;
 *       mermas: Alison).</li>
 *   <li>Si ya hay datos de negocio (productos, insumos, compras o ventas) no hace nada, salvo con
 *       {@code forzar}: entonces agrega solo los maestros que falten y, si aún no hay compras ni
 *       ventas, genera las operaciones. Nunca borra ni modifica lo que ya existe.</li>
 *   <li>Todo pasa por los Services (stock, costo promedio, caja y reportes cuadran igual en H2 y
 *       PostgreSQL); las fechas simuladas se ponen después con {@link FechasDemo}.</li>
 * </ul>
 */
@Component
@ConditionalOnProperty(name = ModoDemo.PROPIEDAD)
public class CargadorDatosDemo {

    private static final Logger log = LoggerFactory.getLogger(CargadorDatosDemo.class);

    private final ConsultasDemo consultas;
    private final EscenarioUsuarios usuarios;
    private final EscenarioMaestros maestros;
    private final EscenarioCatalogo catalogo;
    private final SimulacionOperaciones operaciones;
    private final EscenarioCompras compras;
    private final EscenarioCaja caja;
    private final EscenarioVentas ventas;
    private final EscenarioInventario inventario;
    private final int diasVentas;
    private final int diasCompras;

    CargadorDatosDemo(ConsultasDemo consultas, EscenarioUsuarios usuarios, EscenarioMaestros maestros,
                      EscenarioCatalogo catalogo, SimulacionOperaciones operaciones, EscenarioCompras compras,
                      EscenarioCaja caja, EscenarioVentas ventas, EscenarioInventario inventario,
                      @Value("${domina.demo.dias-ventas:30}") int diasVentas,
                      @Value("${domina.demo.dias-compras:45}") int diasCompras) {
        this.consultas = consultas;
        this.usuarios = usuarios;
        this.maestros = maestros;
        this.catalogo = catalogo;
        this.operaciones = operaciones;
        this.compras = compras;
        this.caja = caja;
        this.ventas = ventas;
        this.inventario = inventario;
        this.diasVentas = diasVentas;
        this.diasCompras = diasCompras;
    }

    public ResultadoDemo cargar(boolean forzar) {
        Optional<UsuarioSesionResponse> admin = consultas.administrador();
        if (admin.isEmpty()) {
            return new ResultadoDemo(ResultadoDemo.Codigo.SIN_ADMINISTRADOR,
                    "Primero abre la aplicación y crea el administrador en la pantalla \"Configuración inicial\"; "
                            + "luego vuelve a ejecutar --datos-demo con la aplicación cerrada.", "");
        }
        long productos = consultas.contar("Producto");
        long insumos = consultas.contar("Insumo");
        long compras = consultas.contar("Compra");
        long ventas = consultas.contar("Venta");
        if (productos + insumos + compras + ventas > 0 && !forzar) {
            return new ResultadoDemo(ResultadoDemo.Codigo.YA_HAY_DATOS,
                    "La base de datos ya tiene datos de negocio (" + productos + " productos, " + insumos
                            + " insumos, " + compras + " compras, " + ventas + " ventas): no se cargó nada. "
                            + "Usa --forzar para agregar solo lo que falta (nunca borra).", "");
        }

        ContextoDemo ctx = new ContextoDemo(diasVentas, diasCompras, forzar);
        ctx.admin = admin.get();
        log.info("Cargando datos de demostración como '{}' ({} días de ventas, {} de compras)…",
                ctx.admin.username(), ctx.diasVentas, ctx.diasCompras);

        usuarios.cargar(ctx);
        maestros.cargar(ctx);
        catalogo.cargar(ctx);

        if (compras + ventas > 0) {
            ctx.avisos.add("Ya había compras o ventas: no se generaron operaciones (compras, ventas, caja, mermas).");
        } else if (consultas.cajaAbierta(ctx.cajaPrincipal) || consultas.cajaAbierta(ctx.cajaBarra)) {
            ctx.avisos.add("Hay una sesión de caja abierta: ciérrala desde la app para generar las operaciones.");
        } else {
            operaciones.simular(ctx);
        }
        String resumen = resumen(ctx);
        return new ResultadoDemo(ResultadoDemo.Codigo.CARGADO, "Datos de demostración cargados.", resumen);
    }

    // ------------------------------------------------------------------ resumen

    private String resumen(ContextoDemo ctx) {
        StringBuilder sb = new StringBuilder();
        sb.append("\n================ DATOS DE DEMOSTRACIÓN ================\n");
        sb.append("Creado en esta ejecución:\n");
        if (ctx.creados.isEmpty()) {
            sb.append("  (los datos maestros ya existían)\n");
        }
        for (Map.Entry<String, Integer> e : ctx.creados.entrySet()) {
            sb.append(String.format("  %-22s %6d%n", e.getKey(), e.getValue()));
        }
        linea(sb, "Compras confirmadas", compras.confirmadas());
        linea(sb, "Compras en borrador", compras.borradores());
        linea(sb, "Ventas", ventas.registradas());
        sb.append(String.format("  %-22s %s%n", "Total vendido", "S/ " + ventas.total().setScale(2, RoundingMode.HALF_UP)));
        linea(sb, "Sesiones de caja", caja.sesiones());
        linea(sb, "  con diferencia", caja.conDiferencia());
        linea(sb, "Ingresos/egresos caja", caja.movimientos());
        linea(sb, "Mermas", inventario.mermas());
        linea(sb, "Ajustes", inventario.ajustes());
        if (ventas.omitidas() > 0) {
            linea(sb, "Ventas omitidas (stock)", ventas.omitidas());
        }

        sb.append("En la base de datos:\n");
        long bajo = consultas.contar("Insumo",
                "e.estado = com.domina.erp.shared.enums.Estado.ACTIVO and e.stockActual > 0 and e.stockActual <= e.stockMinimo");
        long sin = consultas.contar("Insumo",
                "e.estado = com.domina.erp.shared.enums.Estado.ACTIVO and e.stockActual <= 0");
        sb.append(String.format("  %d productos, %d insumos, %d clientes, %d proveedores, %d ventas, %d compras%n",
                consultas.contar("Producto"), consultas.contar("Insumo"), consultas.contar("Cliente"),
                consultas.contar("Proveedor"), consultas.contar("Venta"), consultas.contar("Compra")));
        sb.append(String.format("  Alertas de inventario: %d bajo stock, %d sin stock%n", bajo, sin));
        BigDecimal total = consultas.sumar("select sum(v.total) from Venta v "
                + "where v.estado = com.domina.erp.ventas.entity.EstadoVenta.CONFIRMADA");
        sb.append(String.format("  Ventas confirmadas: S/ %s%n", total.setScale(2, RoundingMode.HALF_UP)));

        sb.append("\nUsuarios (usuario = nombre en minúsculas; contraseña = usuario + \"123\"):\n");
        sb.append(String.format("  %-12s %-14s %-14s %s%n", "Usuario", "Contraseña", "Rol", "Nombre"));
        sb.append(String.format("  %-12s %-14s %-14s %s%n", ctx.admin.username(), "(la tuya)", ctx.admin.rol(),
                ctx.admin.nombres() + " " + ctx.admin.apellidos()));
        for (UsuarioDemo u : DatosCafeteria.USUARIOS) {
            boolean previo = ctx.usuariosPreexistentes.contains(u.username());
            sb.append(String.format("  %-12s %-14s %-14s %s%s%n", u.username(), previo ? "(sin cambios)" : u.password(),
                    u.rol(), u.nombres() + " " + u.apellidos(), previo ? "  [ya existía]" : ""));
        }
        sb.append("\n\"Caja principal\" queda ABIERTA hoy. Esta PC conserva la caja que tenía elegida.\n");
        for (String aviso : ctx.avisos) {
            sb.append("AVISO: ").append(aviso).append('\n');
        }
        sb.append("=======================================================");
        return sb.toString();
    }

    private static void linea(StringBuilder sb, String texto, int valor) {
        if (valor > 0) {
            sb.append(String.format("  %-22s %6d%n", texto, valor));
        }
    }
}
