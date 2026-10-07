package com.domina.erp.ui.comun;

import com.domina.erp.ui.comun.menu.PaginaMenu;

import javax.swing.JComponent;

public interface PantallaModulo {

    PaginaMenu pagina();

    JComponent componente();

    default void alMostrar() {
    }
}
