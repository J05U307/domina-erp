# Contexto para agentes que implementan el plan JavaFX

Proyecto: `/home/josue/Documentos/SISTEMAS-EMPRESARIAS - TAREA/domina-erp`
Rama: `refactor/frontend-javafx` (no cambiar de rama, no hacer push).

## Reglas de trabajo

- Lee primero `README.md` y el doc de la fase que te toque (09-x) en esta carpeta,
  más los docs 02–07 que tu tarea cite. Las APIs del plan son propuestas: respeta
  la idea, ajusta lo necesario y documéntalo en el Javadoc.
- **No hagas `git commit` ni `git push`** salvo que tu encargo lo pida
  explícitamente. Si lo pide: autor = el que ya está en `git config`
  (Josue Cusquisiban) y **sin** líneas `Co-Authored-By` ni menciones a Claude.
- Compilar / probar (Java 21):
  `export JAVA_HOME=/usr/lib/jvm/java-21-openjdk && ./mvnw -q compile`
  `./mvnw -q test -Dtest='NombreTest'` (o `./mvnw -q test` completo).
- Datos de prueba (app cerrada y administrador ya creado):
  `./mvnw spring-boot:run -Dspring-boot.run.arguments=--datos-demo` — carga una
  cafetería completa por los Services y se cierra sin abrir ventanas. Usuarios
  `josue`/`josue123` (CAJERO), `luis`/`luis123` (COMPRAS), `alison`/`alison123`
  (ADMINISTRADOR) y `camila`/`camila123` (ALMACEN). Para probar sin tocar `~/.domina-erp` agrega `--domina.datos=/ruta/temporal`.
  Comandos de Windows y `--forzar`: sección "Datos de prueba" del `README.md` de la raíz.
- Toca solo los archivos de tu encargo. Si necesitas cambiar un componente de
  otro grupo, hazlo mínimo y dilo en tu reporte.
- Textos de UI en español con tildes. Nada de `System.out` (usa SLF4J).
- Sin colores literales fuera de `src/main/resources/ui/css/tokens-*.css`.
  Usa los tokens `-dm-*` (lista en `tokens-claro.css`).
- CSS: cada grupo tiene su archivo `src/main/resources/ui/css/componentes/<grupo>.css`
  (basicos, entradas, bloques, estados, overlays, tabla, complejos, plantillas,
  shell, galeria, graficos). Escribe solo en el de tu grupo.
- Clases CSS con prefijo `dm-` estilo BEM (`.dm-boton--primario`, `.dm-campo__error`).
  Tamaños en `em` o px fijos por componente; radios: sm 6px, md 10px, lg 14px.
  Sombras: `dropshadow(gaussian, -dm-sombra, r, 0, 0, y)`.
- Toda llamada a Controller con `ui.infra.Tareas` (nunca en el hilo de UI).
- Las pantallas solo combinan componentes; si falta algo, se mejora el componente.
- Diálogos de archivos: usa siempre `ui.infra.DialogosArchivo.abrir/guardar` (nunca
  `FileChooser.showOpenDialog` directo): evita que en Linux la ventana se des-maximice.
- Tooltips: usar siempre `ui.infra.Tooltips` (`instalar(nodo, texto)`, `grafico(nodo, texto)`,
  `crear`/`asignar` si el texto va enlazado); nunca `new Tooltip`, `Tooltip.install` ni `setTooltip`
  directo. Reutiliza el tooltip, fija los tiempos y lo aleja del puntero (en Linux/X11 una ventana de
  tooltip bajo el puntero lo hace parpadear). No pongas `-fx-effect` ni tiempos al `.tooltip` en CSS, y
  los nodos con tooltip no deben cambiar tamaño/escala/posición en `:hover`.

## Lo que ya existe (paquete `com.domina.erp.ui`)

- `app/`: `Launcher`, `DominaFxApp`, `SplashPreloader`, `RaizApp` (capas:
  `capaContenido()`, `capaModal()` = StackPane donde se apilan overlays,
  `capaToasts()` = VBox arriba-derecha, `capaPaleta()`; `RaizApp.actual()` estático),
  `ArranqueUi` (decide primera pantalla), `ContextoSpring`, `PruebaHumo` (temporal).
- `tema/`: `Tema` (claro/oscuro, `Tema.alternar()`), `Tokens` (espacios/anchos),
  `Iconos` (constantes Ikon en español + `Iconos.crear(ikon, tam)`), `Duraciones`,
  `Movimiento` (entrar, salir, sacudir, resaltar → pseudo-clase `:resaltada`,
  pulso, contar, anchura, cruzarTema, detener).
- `infra/`: `Tareas`/`Tarea` (segundo plano, cancelar, `enCursoProperty`),
  `Errores` (hoy usa Alert; se cambia a Toasts), `Preferencias`, `Hilos.enUi`,
  `Navegador` (mínimo), `Formato` (cantidad, moneda "S/ 12.50", fecha, fechaHora,
  legible(enum)), `Permisos` (`Permisos.permite(roles...)` estático; ADMIN siempre puede).
- `componentes/basicos/`: `Boton` (primario/secundario/fantasma/peligro/exito/icono,
  `cargando`, `vincularCarga`, `atajo`), `Tono`, `Tamano`, `Badge`, `Estados`
  (registro enum→texto/tono/ícono), `EstadoBadge`, `Avatar`, `Chip`, `Switch`.
- `componentes/entradas/`: `Entrada<V>` (interfaz), `CampoTexto`, `CampoPassword`,
  `CampoArea`, `CampoNumero`, `CampoMoneda`, `CampoCantidad`, `CampoFecha`,
  `RangoFechas` (+ `Rango.de(Atajo, hoy)`), `ComboBuscable<T>`, `ComboEnum<E>`,
  `SegmentedControl<E>`, `CampoBusqueda`, `ParserNumeros`.
- `componentes/bloques/`: `CampoFormulario<V>`, `Formulario`, `Valores`,
  `MapeoErrores`, `Alerta`, `BarraFiltros`, `Filtros`, `EncabezadoPagina`,
  `BarraAcciones`, `Paginador`, `EstadoPaginacion`, `Tarjeta`, `TarjetaKpi`,
  `NivelStock`, `BarraStock`, `Seccion`, `Pestanas`.
- `componentes/estados/`: `EstadoVacio`, `EstadoError`, `Esqueleto`.
- `componentes/tabla/`: `FiltroTexto`, `TipoAccion`, `ContextoAccion<T>`,
  `AccionFila<T>` (editar/ver/cambiarEstado con Deshacer), `ResolutorAcciones`.
- `componentes/overlays/`: `MenuAcciones` (ContextMenu desde AccionFila).

## Datos del backend

Ver `09_fases_y_tareas.md` §6 (Controllers, enums, sesión, errores).
Sin usuario por defecto: el primer arranque muestra "Configuración inicial" para crear el
administrador (`instalacion.InstalacionController`). En tests usar `soporte.UsuariosDePrueba`
(`iniciarSesionAdministrador()`). BD H2 en `~/.domina-erp/`.

## Base de datos portable (H2 hoy, PostgreSQL mañana)

Guía completa en `DOCUMENTACION/Guia_postgresql.md`. Reglas para todo código nuevo:

- Migraciones en SQL estándar. Nada nativo de H2 (`AUTO_INCREMENT`, `CLOB`, columnas generadas, `MERGE`, funciones propias). Tipos: `BIGINT GENERATED BY DEFAULT AS IDENTITY`, `VARCHAR(n)`, `NUMERIC(p,s)`, `TIMESTAMP WITH TIME ZONE`.
- Cada migración nueva se crea **en las dos carpetas**: `db/migration/h2/` y `db/migration/postgresql/`, con el mismo número y nombre. Nunca editar una migración ya aplicada.
- Prohibido `@Query(nativeQuery = true)` y funciones propias del motor; usar JPQL/HQL o métodos derivados.
- Búsquedas de texto: `lower(campo) like lower(concat('%', cast(:buscar as string), '%'))` (en PostgreSQL `LIKE` distingue mayúsculas; no usar `ILIKE`). Parámetros opcionales de texto: `cast(:p as string) is null`.
- Entidades: `GenerationType.IDENTITY`, `BigDecimal` con `precision`/`scale`, `OffsetDateTime`, `@Enumerated(EnumType.STRING)`; sin `columnDefinition`; no usar palabras reservadas (`user`, `order`, `table`, `group`) como nombre de tabla o columna.
- Reglas de unicidad parciales (p. ej. "una sola sesión abierta por caja") difieren por motor: se resuelven por separado en cada carpeta de migración.
