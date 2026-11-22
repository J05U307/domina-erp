package com.domina.erp.caja.entity;

import com.domina.erp.configuracion.entity.MedioPago;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;

/**
 * Vista mínima y de SOLO LECTURA de {@code pago}: solo lo que necesita el cuadre de caja.
 * Se usa {@code monto} (lo aplicado a la venta), nunca {@code monto_recibido}: el vuelto ya
 * salió de la caja. ETAPA 10: reemplazar por la entidad {@code Pago} real.
 */
@Entity
@Immutable
@Table(name = "pago")
@Getter
@NoArgsConstructor
public class PagoVentaCajaLectura {

    @Id
    @Column(name = "id_pago")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_venta", nullable = false)
    private VentaCajaLectura venta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_medio_pago", nullable = false)
    private MedioPago medioPago;

    @Column(name = "monto", nullable = false, precision = 12, scale = 2)
    private BigDecimal monto;
}
