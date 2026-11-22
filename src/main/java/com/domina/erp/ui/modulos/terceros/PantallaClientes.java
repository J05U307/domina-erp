package com.domina.erp.ui.modulos.terceros;

import com.domina.erp.seguridad.Roles;
import com.domina.erp.terceros.consulta.ConsultaDocumentoController;
import com.domina.erp.terceros.controller.ClienteController;
import com.domina.erp.terceros.dto.ClienteResponse;
import com.domina.erp.terceros.entity.TipoCliente;
import com.domina.erp.ui.componentes.basicos.Badge;
import com.domina.erp.ui.componentes.basicos.Estados;
import com.domina.erp.ui.componentes.entradas.ComboEnum;
import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.plantillas.ConfigColeccion;
import com.domina.erp.ui.plantillas.ConfigLista;
import com.domina.erp.ui.plantillas.PantallaLista;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Clientes (doc 12 · 09-5 tarea 4.1; CU-16). Lista paginada y filtrada en el servidor
 * (búsqueda por nombre o documento, estado y tipo); crear/editar en {@link FormularioCliente}.
 * Acceso: ADMINISTRADOR y CAJERO. "Ver ventas" llegará con el módulo de ventas.
 */
@Component
@Lazy
@Pantalla(PaginaMenu.CLIENTES)
public class PantallaClientes extends PantallaLista<ClienteResponse> {

    private final ClienteController clientes;
    private final ConsultaDocumentoController consulta;

    public PantallaClientes(ClienteController clientes, ConsultaDocumentoController consulta) {
        this.clientes = clientes;
        this.consulta = consulta;
    }

    @Override
    protected void configurar(ConfigLista<ClienteResponse> c) {
        c.pagina(PaginaMenu.CLIENTES).icono(Iconos.CLIENTE)
         .escritura(Roles.ADMINISTRADOR, Roles.CAJERO)
         .origenServidor((f, p) -> clientes.listar(LogicaTerceros.aFiltroCliente(f), LogicaTerceros.conOrdenPorDefecto(p)))
         .placeholderBusqueda("Buscar por nombre o documento")
         .filtroEstado(ClienteResponse::estado)
         .filtros(b -> b.combo(LogicaTerceros.CLAVE_TIPO, "Tipo",
                 ComboEnum.de(TipoCliente.class).opcionTodos("Todos")))
         .columnas(t -> t
             .personalizada("Cliente", PantallaClientes::celdaCliente).principal().anchoPreferido(300)
             .texto("Documento", x -> vacioComoGuion(LogicaTerceros.textoDocumento(x.tipoDocumento(), x.numeroDocumento())))
                 .prioridad(2)
             .texto("Teléfono", x -> vacioComoGuion(x.telefono())).secundaria().prioridad(3)
             .texto("Correo", x -> vacioComoGuion(x.correo())).secundaria().prioridad(4)
             .estado("Estado", ClienteResponse::estado))
         .accionPrincipal(AccionFila.editar(this::abrirFormulario))
         .acciones(AccionFila.cambiarEstadoPorId(ClienteResponse::estado, ClienteResponse::id,
                 clientes::cambiarEstado).nombrando(ClienteResponse::nombreMostrado))
         .nuevo("Nuevo cliente", () -> abrirFormulario(null))
         .vacio("Aún no hay clientes", "Registra el primero para asociarlo a tus ventas.")
         .sustantivo("cliente", "clientes").id(ClienteResponse::id);
    }

    /** Nombre mostrado (el que manda) con un badge pequeño del tipo de cliente. */
    private static HBox celdaCliente(ClienteResponse x) {
        Label nombre = new Label(x.nombreMostrado());
        nombre.getStyleClass().add("dm-celda__principal");
        HBox caja = new HBox(8, nombre);
        caja.setAlignment(Pos.CENTER_LEFT);
        if (x.tipoCliente() != null) {
            Estados.Presentacion p = Estados.presentacion(x.tipoCliente());
            caja.getChildren().add(Badge.de(p.texto(), p.tono()));
        }
        return caja;
    }

    private static String vacioComoGuion(String texto) {
        return texto == null || texto.isBlank() ? "—" : texto;
    }

    private void abrirFormulario(ClienteResponse x) {
        FormularioCliente.abrir(clientes, consulta, x, puedeEscribir(), r -> recargarYResaltar(r.id()));
    }
}
