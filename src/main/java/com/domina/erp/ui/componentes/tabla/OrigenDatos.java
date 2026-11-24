package com.domina.erp.ui.componentes.tabla;

/**
 * De dónde saca sus filas una {@link TablaDatos}: {@link OrigenLocal} (lista
 * corta cargada una vez y filtrada en memoria) u {@link OrigenServidor}
 * (el Controller filtra y pagina).
 */
public sealed interface OrigenDatos<T> permits OrigenLocal, OrigenServidor {
}
