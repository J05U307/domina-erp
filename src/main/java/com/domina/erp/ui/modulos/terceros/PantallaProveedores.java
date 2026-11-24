package com.domina.erp.ui.modulos.terceros;

import com.domina.erp.seguridad.Roles;
import com.domina.erp.terceros.consulta.ConsultaDocumentoController;
import com.domina.erp.terceros.controller.ProveedorController;
import com.domina.erp.terceros.dto.ProveedorRequest;
import com.domina.erp.terceros.dto.ProveedorResponse;
import com.domina.erp.terceros.entity.TipoDocumento;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.entradas.ComboEnum;
import com.domina.erp.ui.componentes.overlays.ModalFormulario;
import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.plantillas.ConfigLista;
import com.domina.erp.ui.plantillas.PantallaLista;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.shared.exception.NegocioException;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Proveedores (doc 12 · 09-5 tarea 4.1; CU-11). Lista paginada y filtrada en el servidor;
 * crear/editar en modal. Acceso: ADMINISTRADOR y COMPRAS. "Ver compras" llegará con Compras.
 */
@Component
@Lazy
@Pantalla(PaginaMenu.PROVEEDORES)
public class PantallaProveedores extends PantallaLista<ProveedorResponse> {

    private final ProveedorController proveedores;
    private final ConsultaDocumentoController consulta;

    public PantallaProveedores(ProveedorController proveedores, ConsultaDocumentoController consulta) {
        this.proveedores = proveedores;
        this.consulta = consulta;
    }

    @Override
    protected void configurar(ConfigLista<ProveedorResponse> c) {
        c.pagina(PaginaMenu.PROVEEDORES).icono(Iconos.PROVEEDOR)
         .escritura(Roles.ADMINISTRADOR, Roles.COMPRAS)
         .origenServidor((f, p) -> proveedores.listar(LogicaTerceros.aFiltroProveedor(f),
                 LogicaTerceros.conOrdenPorDefecto(p)))
         .placeholderBusqueda("Buscar por nombre o documento")
         .filtroEstado(ProveedorResponse::estado)
         .columnas(t -> t
             .texto("Proveedor", ProveedorResponse::nombreRazonSocial).principal()
             .texto("Documento", x -> guion(LogicaTerceros.textoDocumento(x.tipoDocumento(), x.numeroDocumento())))
                 .prioridad(2)
             .texto("Teléfono", x -> guion(x.telefono())).secundaria().prioridad(3)
             .texto("Correo", x -> guion(x.correo())).secundaria().prioridad(4)
             .estado("Estado", ProveedorResponse::estado))
         .accionPrincipal(AccionFila.editar(this::abrirFormulario))
         .acciones(AccionFila.cambiarEstadoPorId(ProveedorResponse::estado, ProveedorResponse::id,
                 proveedores::cambiarEstado).nombrando(ProveedorResponse::nombreRazonSocial))
         .nuevo("Nuevo proveedor", () -> abrirFormulario(null))
         .vacio("Aún no hay proveedores", "Registra el primero para poder cargar tus compras.")
         .sustantivo("proveedor", "proveedores").id(ProveedorResponse::id);
    }

    private static String guion(String texto) {
        return texto == null || texto.isBlank() ? "—" : texto;
    }

    /** Crear ({@code x == null}), editar o ver (rol de solo lectura). */
    private void abrirFormulario(ProveedorResponse x) {
        boolean escribe = puedeEscribir();
        CampoFormulario<String> nombre = CampoFormulario.texto("nombreRazonSocial", "Nombre o razón social")
                .obligatorio().max(150).valor(x, ProveedorResponse::nombreRazonSocial).anchoCompleto();
        CampoFormulario<TipoDocumento> docTipo = CampoFormulario.de("tipoDocumento", "Tipo de documento",
                ComboEnum.de(TipoDocumento.class).opcionTodos(LogicaTerceros.SIN_DOCUMENTO))
                .valor(x == null ? TipoDocumento.RUC : x.tipoDocumento());
        Autorelleno relleno = new Autorelleno();
        CampoFormulario<String> docNumero = BuscadorDocumento.crear(consulta, docTipo, "numeroDocumento", "Número de documento")
                .alPersona(p -> relleno.aplicar("RENIEC", Map.of(nombre, LogicaTerceros.nombreCompleto(p.nombres(), p.apellidos()))))
                .alEmpresa(e -> relleno.aplicar("SUNAT", Map.of(nombre, e.razonSocial() == null ? "" : e.razonSocial())))
                .campo()
                .valor(x, ProveedorResponse::numeroDocumento)
                .validar(n -> LogicaTerceros.errorDocumento(docTipo.getValor(), n));
        CampoFormulario<String> telefono = CampoFormulario.texto("telefono", "Teléfono").max(20)
                .valor(x, ProveedorResponse::telefono);
        CampoFormulario<String> correo = CampoFormulario.texto("correo", "Correo").max(150)
                .valor(x, ProveedorResponse::correo)
                .validar(v -> v.contains("@") && !v.startsWith("@") && !v.endsWith("@") ? null : "Correo no válido");

        ModalFormulario.<ProveedorRequest, ProveedorResponse>nuevo(
                x == null ? "Nuevo proveedor" : escribe ? "Editar proveedor" : "Proveedor")
            .columnas(2)
            .campo(nombre, docTipo, docNumero, telefono, correo)
            .construir(v -> new ProveedorRequest(v.enumeracion("tipoDocumento"), v.textoONulo("numeroDocumento"),
                    v.texto("nombreRazonSocial"), v.textoONulo("telefono"), v.textoONulo("correo")))
            .guardar(req -> {
                try {
                    return x == null ? proveedores.crear(req) : proveedores.actualizar(x.id(), req);
                } catch (NegocioException ex) {
                    throw LogicaTerceros.enCampoDocumento(ex);
                }
            })
            .guardarYCrearOtro(x == null, "Guardar y crear otro")
            .soloLectura(!escribe)
            .exito(r -> "Proveedor guardado: " + r.nombreRazonSocial())
            .alGuardar(r -> recargarYResaltar(r.id()))
            .abrir();
    }
}
