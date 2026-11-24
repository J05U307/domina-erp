package com.domina.erp.ui.modulos.terceros;

import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.terceros.consulta.ConsultaDocumentoController;
import com.domina.erp.terceros.controller.ClienteController;
import com.domina.erp.terceros.dto.ClienteCreateRequest;
import com.domina.erp.terceros.dto.ClienteResponse;
import com.domina.erp.terceros.dto.ClienteUpdateRequest;
import com.domina.erp.terceros.entity.TipoCliente;
import com.domina.erp.terceros.entity.TipoDocumento;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.entradas.ComboEnum;
import com.domina.erp.ui.componentes.overlays.ModalFormulario;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;

import java.util.LinkedHashMap;
import java.util.Map;

import java.util.function.Consumer;

/**
 * Modal de cliente (CU-16). El segmento Persona/Empresa va arriba y decide qué campos se ven:
 * Persona → nombres y apellidos; Empresa → razón social. El documento es tipo + número en la
 * misma fila (con sugerencia según el tipo de cliente y validación local de longitud DNI/RUC).
 * Claves de campo = componentes de {@code ClienteCreateRequest}/{@code ClienteUpdateRequest}.
 */
public final class FormularioCliente {

    private FormularioCliente() {
    }

    /** Crear ({@code x == null}), editar o ver (rol de solo lectura). */
    static void abrir(ClienteController clientes, ConsultaDocumentoController consulta, ClienteResponse x, boolean escribe,
                      Consumer<ClienteResponse> alGuardar) {
        abrir(clientes, consulta, x, escribe, true, alGuardar);
    }

    /**
     * Alta rápida desde otra pantalla (POS): modal "Nuevo cliente" sin "Guardar y crear otro";
     * {@code alGuardar} recibe el cliente creado (p. ej. para dejarlo elegido en el combo).
     */
    public static void nuevo(ClienteController clientes, ConsultaDocumentoController consulta,
                             Consumer<ClienteResponse> alGuardar) {
        abrir(clientes, consulta, null, true, false, alGuardar);
    }

    private static void abrir(ClienteController clientes, ConsultaDocumentoController consulta, ClienteResponse x,
                              boolean escribe, boolean crearOtro, Consumer<ClienteResponse> alGuardar) {
        CampoFormulario<TipoCliente> tipo = CampoFormulario.segmentado("tipoCliente", "Tipo de cliente", TipoCliente.class)
                .valor(x == null ? TipoCliente.PERSONA : x.tipoCliente()).anchoCompleto();
        // Propiedades (no Bindings): un binding sin dueño lo recoge el GC y el campo dejaría de reaccionar.
        BooleanProperty esPersona = new SimpleBooleanProperty(LogicaTerceros.muestraNombres(tipo.getValor()));
        BooleanProperty esEmpresa = new SimpleBooleanProperty(LogicaTerceros.muestraRazonSocial(tipo.getValor()));
        tipo.entrada().valorProperty().addListener((o, a, b) -> {
            esPersona.set(LogicaTerceros.muestraNombres(b));
            esEmpresa.set(LogicaTerceros.muestraRazonSocial(b));
        });

        CampoFormulario<String> nombres = CampoFormulario.texto("nombres", "Nombres").obligatorio().max(100)
                .valor(x, ClienteResponse::nombres).visibleSi(esPersona);
        CampoFormulario<String> apellidos = CampoFormulario.texto("apellidos", "Apellidos").obligatorio().max(100)
                .valor(x, ClienteResponse::apellidos).visibleSi(esPersona);
        CampoFormulario<String> razon = CampoFormulario.texto("razonSocial", "Razón social").obligatorio().max(150)
                .valor(x, ClienteResponse::razonSocial).visibleSi(esEmpresa).anchoCompleto();

        CampoFormulario<TipoDocumento> docTipo = CampoFormulario.de("tipoDocumento", "Tipo de documento",
                ComboEnum.de(TipoDocumento.class).opcionTodos(LogicaTerceros.SIN_DOCUMENTO));
        Autorelleno relleno = new Autorelleno();
        BuscadorDocumento buscador = BuscadorDocumento.crear(consulta, docTipo, "numeroDocumento", "Número de documento")
                .alPersona(p -> {
                    tipo.setValor(TipoCliente.PERSONA);
                    Map<CampoFormulario<String>, String> m = new LinkedHashMap<>();
                    m.put(nombres, p.nombres());
                    m.put(apellidos, p.apellidos());
                    relleno.aplicar("RENIEC", m);
                })
                .alEmpresa(e -> {
                    if (LogicaTerceros.esRucDeEmpresa(e.ruc())) {
                        tipo.setValor(TipoCliente.EMPRESA);
                    }
                    relleno.aplicar("SUNAT", Map.of(razon, e.razonSocial() == null ? "" : e.razonSocial()));
                });
        CampoFormulario<String> docNumero = buscador.campo()
                .valor(x, ClienteResponse::numeroDocumento)
                .validar(n -> LogicaTerceros.errorDocumento(docTipo.getValor(), n));
        if (x == null) {
            docTipo.valor(LogicaTerceros.documentoSugerido(TipoCliente.PERSONA));
        } else {
            docTipo.valor(x, ClienteResponse::tipoDocumento);
        }
        // Al cambiar el tipo de cliente se sugiere el documento típico, salvo que ya haya número escrito.
        tipo.entrada().valorProperty().addListener((o, a, b) -> {
            if (b != null && (docNumero.getValor() == null || docNumero.getValor().isBlank())) {
                docTipo.setValor(LogicaTerceros.documentoSugerido(b));
            }
        });

        CampoFormulario<String> telefono = CampoFormulario.texto("telefono", "Teléfono").max(20)
                .valor(x, ClienteResponse::telefono);
        CampoFormulario<String> correo = CampoFormulario.texto("correo", "Correo").max(150)
                .valor(x, ClienteResponse::correo)
                .validar(c -> c.contains("@") && !c.startsWith("@") && !c.endsWith("@") ? null : "Correo no válido");

        ModalFormulario<Object, ClienteResponse> m = ModalFormulario.<Object, ClienteResponse>nuevo(
                x == null ? "Nuevo cliente" : escribe ? "Editar cliente" : "Cliente");
        m.columnas(2)
         .campo(tipo, nombres, apellidos, razon, docTipo, docNumero, telefono, correo)
         .construir(v -> {
             TipoCliente t = v.enumeracion("tipoCliente");
             boolean persona = LogicaTerceros.muestraNombres(t);
             String nom = persona ? v.textoONulo("nombres") : null;
             String ape = persona ? v.textoONulo("apellidos") : null;
             String rs = persona ? null : v.textoONulo("razonSocial");
             TipoDocumento td = v.enumeracion("tipoDocumento");
             String num = v.textoONulo("numeroDocumento");
             String tel = v.textoONulo("telefono");
             String cor = v.textoONulo("correo");
             return x == null
                     ? new ClienteCreateRequest(t, td, num, nom, ape, rs, tel, cor)
                     : new ClienteUpdateRequest(t, td, num, nom, ape, rs, tel, cor);
         })
         .guardar(q -> {
             try {
                 return x == null ? clientes.crear((ClienteCreateRequest) q)
                         : clientes.actualizar(x.id(), (ClienteUpdateRequest) q);
             } catch (NegocioException ex) {
                 throw LogicaTerceros.enCampoDocumento(ex);
             }
         })
         .guardarYCrearOtro(x == null && crearOtro, "Guardar y crear otro")
         .soloLectura(!escribe)
         .exito(r -> "Cliente guardado: " + r.nombreMostrado())
         .alGuardar(alGuardar)
         .abrir();
    }
}
