package com.domina.erp.compras.entity;

import com.domina.erp.inventario.entity.Insumo;
import com.domina.erp.inventario.entity.UnidadMedida;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Doc 6 §15. Factor, cantidad base y subtotal los calcula {@code CompraService}. */
@Entity
@Table(name = "detalle_compra")
@Getter
@Setter
@NoArgsConstructor
public class DetalleCompra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_detalle_compra")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_compra", nullable = false)
    private Compra compra;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_insumo", nullable = false)
    private Insumo insumo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_unidad_compra", nullable = false)
    private UnidadMedida unidadCompra;

    @Column(name = "cantidad_compra", nullable = false, precision = 14, scale = 4)
    private BigDecimal cantidadCompra;

    @Column(name = "factor_conversion", nullable = false, precision = 14, scale = 6)
    private BigDecimal factorConversion;

    @Column(name = "cantidad_base", nullable = false, precision = 14, scale = 4)
    private BigDecimal cantidadBase;

    @Column(name = "costo_unitario", nullable = false, precision = 12, scale = 4)
    private BigDecimal costoUnitario;

    @Column(name = "subtotal", nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal;
}
