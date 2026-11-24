package com.domina.erp.shared.archivos;

/** La clave no existe en el almacén (se borró a mano o nunca se subió). */
public class ArchivoNoEncontradoException extends AlmacenNoDisponibleException {

    public ArchivoNoEncontradoException(String clave) {
        super("No se encontró el archivo " + clave + ".");
    }
}
