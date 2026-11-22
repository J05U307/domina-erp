package com.domina.erp.ui.modulos.seguridad;

import com.domina.erp.seguridad.Roles;
import com.domina.erp.seguridad.controller.RolController;
import com.domina.erp.seguridad.dto.RolRequest;
import com.domina.erp.seguridad.dto.RolResponse;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.overlays.Drawer;
import com.domina.erp.ui.componentes.overlays.ModalFormulario;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.plantillas.ConfigTarjetas;
import com.domina.erp.ui.plantillas.PantallaTarjetas;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;


/**
 * Roles del sistema (doc 12 · 09-4 tarea 3.4; HU SEG-07, SEG-08, SEG-09). Solo ADMINISTRADOR.
 *
 * <p>Los cuatro roles son FIJOS (los permisos se comprueban por nombre en los Services): no se
 * crean, renombran ni desactivan; solo se edita la descripción. Al elegir un rol se abre un
 * {@link Drawer} con sus permisos ({@link PermisosRol}) y los usuarios activos que lo tienen.</p>
 */
@Component
@Lazy
@Pantalla(PaginaMenu.ROLES)
public class PantallaRoles extends PantallaTarjetas<RolResponse> {

    private static final Logger log = LoggerFactory.getLogger(PantallaRoles.class);

    private final RolController roles;

    public PantallaRoles(RolController roles) {
        this.roles = roles;
    }

    @Override
    protected void configurar(ConfigTarjetas<RolResponse> c) {
        c.pagina(PaginaMenu.ROLES).icono(Iconos.ROL)
         .subtitulo("Los roles son fijos; cada uno define qué puede ver y hacer un usuario.")
         .escritura(Roles.ADMINISTRADOR)
         .origenLocal(roles::listar)
         .busquedaPor(RolResponse::nombre, RolResponse::descripcion)
         .porDefecto(r -> Iconos.ROL, RolResponse::nombre, RolResponse::descripcion, null)
         .accionPrincipal(AccionFila.<RolResponse>nueva("Ver permisos", Iconos.OJO).ejecutar(this::abrirPanel))
         .acciones(AccionFila.<RolResponse>nueva("Editar descripción", Iconos.EDITAR)
                 .roles(Roles.ADMINISTRADOR).ejecutar(r -> editarDescripcion(r, null)))
         .vacio("No hay roles", "Los roles del sistema no se encontraron.")
         .sustantivo("rol", "roles").id(RolResponse::id);
    }

    /** Drawer a la derecha con la descripción, los usuarios activos y los permisos del rol. */
    private void abrirPanel(RolResponse rol) {
        PanelPermisosRol panel = new PanelPermisosRol(rol);
        Drawer d = Drawer.nuevo(rol.nombre()).subtitulo("Rol fijo del sistema");
        d.contenido(panel.nodo());
        Boton editar = Boton.secundario("Editar descripción", Iconos.EDITAR)
                .alPulsar(() -> editarDescripcion(rol, panel));
        if (puedeEscribir()) {
            d.pie(editar, Boton.primario("Cerrar").alPulsar(d::cerrar));
        } else {
            d.pie(Boton.primario("Cerrar").alPulsar(d::cerrar));
        }
        d.abrir();
        tarea(Tareas.ejecutar(() -> roles.usuariosActivos(rol.id()),
                panel::usuariosActivos,
                e -> {
                    log.warn("No se pudo contar los usuarios del rol {}", rol.nombre(), e);
                    panel.usuariosNoDisponible();
                }));
    }

    /** Solo la descripción es editable; el nombre se muestra bloqueado. */
    private void editarDescripcion(RolResponse x, PanelPermisosRol panel) {
        CampoFormulario<String> nombre = CampoFormulario.texto("nombre", "Nombre").obligatorio().max(50)
                .valor(x, RolResponse::nombre).deshabilitado()
                .ayuda("Los roles son fijos: el nombre no se puede cambiar.");
        ModalFormulario.<RolRequest, RolResponse>nuevo("Editar descripción")
            .campo(nombre, CampoFormulario.area("descripcion", "Descripción").max(200)
                    .valor(x, RolResponse::descripcion))
            .construir(v -> new RolRequest(x.nombre(), v.textoONulo("descripcion")))
            .guardar(req -> roles.actualizar(x.id(), req))
            .exito(r -> "Descripción guardada: " + r.nombre())
            .alGuardar(r -> {
                if (panel != null) {
                    panel.descripcion(r.descripcion());
                }
                recargarYResaltar(r.id());
            })
            .abrir();
    }
}
