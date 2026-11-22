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
Usuario inicial: `admin` / `admin123`. BD H2 en `~/.domina-erp/`.
