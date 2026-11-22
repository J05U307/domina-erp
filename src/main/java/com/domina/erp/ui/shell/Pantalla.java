package com.domina.erp.ui.shell;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marca un bean {@link PantallaModulo} con la página del menú que atiende.
 * El {@code Navegador} la lee sin instanciar el bean.
 *
 * <pre>{@code
 * @Component @Lazy @Pantalla(PaginaMenu.CATEGORIAS)
 * public class PantallaCategorias extends PantallaLista<CategoriaResponse> { ... }
 * }</pre>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Pantalla {
    PaginaMenu value();
}
