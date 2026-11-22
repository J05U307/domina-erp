package com.domina.erp.shared.archivos;

import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.ReglaNegocioException;

import java.util.List;

/** El archivo no se acepta: tipo no permitido, vacío, demasiado grande o clave inválida. */
public class ArchivoNoValidoException extends ReglaNegocioException {

    public static final String TIPO_NO_PERMITIDO = "ARCHIVO_TIPO_NO_PERMITIDO";
    public static final String DEMASIADO_GRANDE = "ARCHIVO_DEMASIADO_GRANDE";
    public static final String VACIO = "ARCHIVO_VACIO";
    public static final String CLAVE_INVALIDA = "ARCHIVO_CLAVE_INVALIDA";

    public ArchivoNoValidoException(String codigo, String mensaje) {
        super(codigo, mensaje, List.of(new DetalleError("archivo", mensaje)));
    }
}
