package com.domina.erp.caja.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/**
 * Qué caja usa ESTA PC. Nunca va a Git ni a la BD compartida.
 *
 * <ol>
 *   <li>{@code domina.caja.id} en {@code config/local.properties} (o variable de entorno
 *       {@code DOMINA_CAJA_ID}): fijada por quien instala la PC; si existe, manda.</li>
 *   <li>Si no, la elegida desde la UI con {@link #guardar(Long)}, guardada en las preferencias
 *       del usuario del sistema operativo ({@link Preferences}: registro en Windows, archivos en
 *       el home en Linux), nodo {@code domina.caja.nodo-preferencias}.</li>
 * </ol>
 */
@Component
public class CajaLocal {

    static final String CLAVE = "caja.id";

    private static final Logger log = LoggerFactory.getLogger(CajaLocal.class);

    private final Long idFijo;
    private final Preferences nodo;
    /** Caja fijada en memoria por un proceso interno (cargador de datos demo); manda sobre todo. */
    private volatile Long idTemporal;

    public CajaLocal(@Value("${domina.caja.id:${DOMINA_CAJA_ID:}}") String idConfigurado,
                     @Value("${domina.caja.nodo-preferencias:domina-erp/caja}") String rutaNodo) {
        this.idFijo = convertir(idConfigurado);
        this.nodo = Preferences.userRoot().node(rutaNodo);
    }

    /** Id de la caja de esta PC, o vacío si aún no se eligió. */
    public Optional<Long> idCaja() {
        if (idTemporal != null) {
            return Optional.of(idTemporal);
        }
        if (idFijo != null) {
            return Optional.of(idFijo);
        }
        return Optional.ofNullable(convertir(nodo.get(CLAVE, null)));
    }

    /** true si la caja la fija {@code config/local.properties} (la UI no debería ofrecer cambiarla). */
    public boolean esFija() {
        return idFijo != null;
    }

    /**
     * Usa {@code idCaja} solo en memoria hasta cerrar el {@link Restaurar} devuelto, sin tocar
     * {@code config/local.properties} ni las preferencias de la PC (la caja elegida por el usuario
     * sigue intacta). Pensado para procesos internos como el cargador de datos de demostración.
     */
    public Restaurar usarTemporalmente(Long idCaja) {
        Long anterior = idTemporal;
        idTemporal = idCaja;
        return () -> idTemporal = anterior;
    }

    /** Deshace {@link #usarTemporalmente(Long)}; {@code close()} no lanza excepciones. */
    @FunctionalInterface
    public interface Restaurar extends AutoCloseable {
        @Override
        void close();
    }

    /** Guarda la caja elegida en las preferencias locales (null = olvidarla). */
    public void guardar(Long idCaja) {
        if (idCaja == null) {
            nodo.remove(CLAVE);
        } else {
            nodo.put(CLAVE, idCaja.toString());
        }
        try {
            nodo.flush();
        } catch (BackingStoreException ex) {
            log.warn("No se pudo guardar la caja de esta PC en las preferencias locales", ex);
        }
        if (idFijo != null) {
            log.warn("domina.caja.id={} en config/local.properties tiene prioridad sobre la caja elegida ({})",
                    idFijo, idCaja);
        }
    }

    private static Long convertir(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(texto.trim());
        } catch (NumberFormatException ex) {
            log.warn("Id de caja no válido en la configuración local: {}", texto);
            return null;
        }
    }
}
