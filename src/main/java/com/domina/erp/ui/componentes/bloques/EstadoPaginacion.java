package com.domina.erp.ui.componentes.bloques;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/**
 * Estado de la paginación (lógica pura, testeable). {@code pagina} empieza en 0.
 *
 * <pre>{@code
 * new EstadoPaginacion(0, 20, 134).texto(); // "1–20 de 134"
 * }</pre>
 */
public record EstadoPaginacion(int pagina, int tamano, long total) {

    public static EstadoPaginacion inicial(int tamano) {
        return new EstadoPaginacion(0, tamano, 0);
    }

    public long desde() {
        return total == 0 ? 0 : (long) pagina * tamano + 1;
    }

    public long hasta() {
        return Math.min(total, (long) (pagina + 1) * tamano);
    }

    public int totalPaginas() {
        return total == 0 ? 1 : (int) ((total + tamano - 1) / tamano);
    }

    public boolean hayAnterior() {
        return pagina > 0;
    }

    public boolean haySiguiente() {
        return (long) (pagina + 1) * tamano < total;
    }

    public String texto() {
        if (total == 0) {
            return "0 resultados";
        }
        return desde() + "–" + hasta() + " de " + total;
    }

    public EstadoPaginacion siguiente() {
        return haySiguiente() ? new EstadoPaginacion(pagina + 1, tamano, total) : this;
    }

    public EstadoPaginacion anterior() {
        return hayAnterior() ? new EstadoPaginacion(pagina - 1, tamano, total) : this;
    }

    public EstadoPaginacion primera() {
        return new EstadoPaginacion(0, tamano, total);
    }

    public EstadoPaginacion conTamano(int nuevo) {
        return new EstadoPaginacion(0, nuevo, total);
    }

    /** Ajusta el total; si la página quedó fuera de rango, vuelve a la última válida. */
    public EstadoPaginacion conTotal(long nuevoTotal) {
        EstadoPaginacion e = new EstadoPaginacion(pagina, tamano, nuevoTotal);
        if (e.pagina >= e.totalPaginas()) {
            return new EstadoPaginacion(Math.max(0, e.totalPaginas() - 1), tamano, nuevoTotal);
        }
        return e;
    }

    public Pageable toPageable() {
        return PageRequest.of(pagina, tamano);
    }
}
