package com.domina.erp.ui.modulos.seguridad;

import com.domina.erp.seguridad.Roles;
import com.domina.erp.seguridad.controller.RolController;
import com.domina.erp.seguridad.dto.RolRequest;
import com.domina.erp.seguridad.dto.RolResponse;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.overlays.ModalFormulario;
import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.plantillas.ConfigTarjetas;
import com.domina.erp.ui.plantillas.PantallaTarjetas;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Roles del sistema (doc 12 · 09-4 tarea 3.4; HU SEG-07, SEG-08, SEG-09).
 * Tarjetas con editar en modal y activar/desactivar con deshacer. Solo ADMINISTRADOR.
 *
 * <p>Desvío del plan: el backend no impide renombrar ni desactivar los roles base, pero
 * los permisos se comprueban por nombre ({@code Roles.*}); renombrar o desactivar uno
 * dejaría el sistema sin acceso. Por eso en los roles base el nombre se muestra
 * bloqueado y no se ofrece "Desactivar".</p>
 */
@Component
@Lazy
@Pantalla(PaginaMenu.ROLES)
public class PantallaRoles extends PantallaTarjetas<RolResponse> {

    private static final Set<String> BASE =
            Set.of(Roles.ADMINISTRADOR, Roles.CAJERO, Roles.COMPRAS, Roles.ALMACEN);

    private final RolController roles;

    public PantallaRoles(RolController roles) {
        this.roles = roles;
    }

    /** ¿Es uno de los cuatro roles que el sistema usa para sus permisos? */
    static boolean esBase(RolResponse r) {
        return r != null && r.nombre() != null && BASE.contains(r.nombre());
    }

    @Override
    protected void configurar(ConfigTarjetas<RolResponse> c) {
        c.pagina(PaginaMenu.ROLES).icono(Iconos.ROL)
         .escritura(Roles.ADMINISTRADOR)
         .origenLocal(roles::listar)
         .busquedaPor(RolResponse::nombre, RolResponse::descripcion)
         .filtroEstado(RolResponse::estado)
         .porDefecto(r -> Iconos.ROL, RolResponse::nombre, RolResponse::descripcion, RolResponse::estado)
         .accionPrincipal(AccionFila.editar(this::abrirFormulario))
         .acciones(AccionFila.cambiarEstadoPorId(RolResponse::estado, RolResponse::id, roles::cambiarEstado)
                 .nombrando(RolResponse::nombre).visibleSi(r -> !esBase(r)))
         .nuevo("Nuevo rol", () -> abrirFormulario(null))
         .vacio("Aún no hay roles", "Crea el primero para agrupar las funciones de tus usuarios.")
         .sustantivo("rol", "roles").id(RolResponse::id);
    }

    /** Crear ({@code x == null}), editar o ver. */
    private void abrirFormulario(RolResponse x) {
        boolean escribe = puedeEscribir();
        boolean base = esBase(x);
        String titulo = x == null ? "Nuevo rol" : escribe ? "Editar rol" : "Rol";
        CampoFormulario<String> nombre = CampoFormulario.texto("nombre", "Nombre").obligatorio().max(50)
                .valor(x, RolResponse::nombre);
        if (base) {
            nombre.deshabilitado().ayuda("Rol base del sistema: su nombre no se puede cambiar.");
        }
        ModalFormulario.<RolRequest, RolResponse>nuevo(titulo)
            .campo(nombre, CampoFormulario.area("descripcion", "Descripción").max(200)
                    .valor(x, RolResponse::descripcion))
            .construir(v -> new RolRequest(v.texto("nombre"), v.textoONulo("descripcion")))
            .guardar(req -> x == null ? roles.crear(req) : roles.actualizar(x.id(), req))
            .guardarYCrearOtro(x == null, "Guardar y crear otro")
            .soloLectura(!escribe)
            .exito(r -> "Rol guardado: " + r.nombre())
            .alGuardar(r -> recargarYResaltar(r.id()))
            .abrir();
    }
}
