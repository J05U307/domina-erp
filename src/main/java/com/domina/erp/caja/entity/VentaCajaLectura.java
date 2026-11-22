package com.domina.erp.caja.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

/**
 * Vista mínima y de SOLO LECTURA de {@code venta} para sumar los pagos de una sesión de caja.
 * ETAPA 10: cuando exista la entidad {@code Venta} (paquete ventas), reemplazar esta clase y
 * {@link PagoVentaCajaLectura} por las entidades reales y mover la consulta de totales.
 */
@Entity
@Immutable
@Table(name = "venta")
@Getter
@NoArgsConstructor
public class VentaCajaLectura {

    /** Estado de venta que cuenta para la caja (V1: EN_PROCESO / CONFIRMADA). */
    public static final String ESTADO_CONFIRMADA = "CONFIRMADA";

    @Id
    @Column(name = "id_venta")
    private Long id;

    @Column(name = "id_sesion_caja", nullable = false)
    private Long idSesionCaja;

    @Column(name = "estado", nullable = false, length = 20)
    private String estado;
}
