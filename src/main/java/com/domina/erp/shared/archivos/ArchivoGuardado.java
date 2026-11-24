package com.domina.erp.shared.archivos;

/**
 * Resultado de guardar un archivo en un {@link AlmacenArchivos}.
 *
 * @param clave          identificador estable dentro del almacén
 *                       ({@code compras/2026/11/<uuid>-factura-001.pdf}); es lo que se guarda en la BD
 * @param nombreOriginal nombre con el que el usuario lo eligió ("Factura 001.pdf")
 * @param tamano         bytes
 * @param tipoMime       {@code application/pdf}, {@code image/png}, {@code image/jpeg}
 */
public record ArchivoGuardado(String clave, String nombreOriginal, long tamano, String tipoMime) {
}
