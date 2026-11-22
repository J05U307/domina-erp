package com.domina.erp.terceros.consulta;

import com.domina.erp.terceros.consulta.dominio.DatosEmpresa;
import com.domina.erp.terceros.consulta.dominio.DatosPersona;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Decorator: caché en memoria con TTL y tamaño máximo (LRU) sobre cualquier {@link ConsultaIdentidad}.
 * Los "no encontrado" se guardan por menos tiempo; los fallos técnicos no se cachean. Thread-safe.
 */
public class ConsultaIdentidadConCache implements ConsultaIdentidad {

    private final ConsultaIdentidad delegado;
    private final Duration ttl;
    private final Duration ttlNoEncontrado;
    private final int maximo;
    private final Clock reloj;
    private final Map<String, Entrada> entradas;

    public ConsultaIdentidadConCache(ConsultaIdentidad delegado, Duration ttl, int maximo, Clock reloj) {
        this.delegado = delegado;
        this.ttl = ttl;
        this.ttlNoEncontrado = ttl.dividedBy(6).compareTo(Duration.ofMinutes(10)) < 0 ? ttl.dividedBy(6) : Duration.ofMinutes(10);
        this.maximo = Math.max(1, maximo);
        this.reloj = reloj;
        this.entradas = new LinkedHashMap<>(16, 0.75f, true);
    }

    @Override
    public Optional<DatosPersona> porDni(String dni) {
        return obtener("DNI:" + dni, () -> delegado.porDni(dni));
    }

    @Override
    public Optional<DatosEmpresa> porRuc(String ruc) {
        return obtener("RUC:" + ruc, () -> delegado.porRuc(ruc));
    }

    @Override
    public boolean disponible() {
        return delegado.disponible();
    }

    @SuppressWarnings("unchecked")
    private <T> Optional<T> obtener(String clave, Supplier<Optional<T>> consulta) {
        Instant ahora = reloj.instant();
        synchronized (entradas) {
            Entrada entrada = entradas.get(clave);
            if (entrada != null) {
                if (ahora.isBefore(entrada.vence())) {
                    return (Optional<T>) entrada.valor();
                }
                entradas.remove(clave);
            }
        }
        // La llamada remota va fuera del candado para no bloquear otras consultas.
        Optional<T> valor = consulta.get();
        Instant vence = reloj.instant().plus(valor.isPresent() ? ttl : ttlNoEncontrado);
        synchronized (entradas) {
            entradas.put(clave, new Entrada(valor, vence));
            podar();
        }
        return valor;
    }

    private void podar() {
        Iterator<Map.Entry<String, Entrada>> it = entradas.entrySet().iterator();
        while (entradas.size() > maximo && it.hasNext()) {
            it.next();
            it.remove();
        }
    }

    private record Entrada(Optional<?> valor, Instant vence) {
    }
}
