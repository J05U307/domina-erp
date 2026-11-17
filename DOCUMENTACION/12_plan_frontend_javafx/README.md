# Plan de migración del frontend a JavaFX

## ERP -- Domina Café de Especialidad

**Documento 12 · Plan de trabajo.** Describe qué se va a construir, cómo
se va a construir, en qué orden y qué falta del sistema. Está pensado
para que **cualquier integrante del equipo o cualquier agente de IA**
pueda leerlo e implementar sin haber estado en la conversación donde se
decidió.

Fecha de la decisión: 2026-11-17.

------------------------------------------------------------------------

# 1. Contexto en 30 segundos

-   El backend (Spring Boot sin web, Services, Controllers, DTOs, JPA,
    Flyway) **está bien y no cambia**.
-   El frontend actual está hecho en **Java Swing** (`src/main/java/com/domina/erp/ui/`,
    41 archivos, ~5.500 líneas). Se ve anticuado, todas las pantallas se
    sienten iguales y hay mucho código repetido (11 `TableModel` casi
    iguales, el helper `boton()` copiado en 11 archivos, `JOptionPane`
    suelto en 8 pantallas, ninguna llamada en segundo plano).
-   Se decidió **reescribir todo el frontend en JavaFX** con un sistema
    de diseño propio y una librería de componentes reutilizables.
-   **No se toma el frontend Swing como referencia de diseño ni de
    flujo.** Solo se reutiliza lo que no es visual: `PaginaMenu` (menú
    por rol), `PantallaModulo` (adaptada), `Formato` y la lógica de
    `Dialogos.construirMensaje`.

------------------------------------------------------------------------

# 2. Decisiones tomadas (no se vuelven a discutir)

  Tema                      Decisión
  ------------------------- --------------------------------------------------------------
  Lenguaje                  **Java 21** (se mantiene)
  UI base                   **JavaFX (OpenJFX) 23**
  Tema visual               **AtlantaFX** (base Primer claro/oscuro) + tokens propios
  Íconos                    **Ikonli** (pack Feather; Material2 si falta alguno)
  Controles extra           **ControlsFX** (opcional: combos con buscador, validación)
  Fuente                    **Inter**, empaquetada dentro del proyecto
  Gráficos                  Charts nativos de JavaFX con estilo propio
  Estilo                    CSS de JavaFX; **tokens en un solo archivo**
  Animaciones               API de animación de JavaFX + `Animations` de AtlantaFX + transiciones CSS (JavaFX 23)
  Construcción de UI        **Componentes en código Java + CSS** (sin FXML salvo excepción justificada)
  Sistemas operativos       Debe arrancar igual en **Windows y Linux**
  Distribución              **Jar ejecutable** (uno para Windows y otro para Linux); requiere **Java 21+ instalado**. **No** se empaqueta Java dentro de la app (para que no pese de más)

**¿Por qué Java 21 y no 25?** Las PC de la universidad tienen una
versión de Java desconocida. Instalar Java 25 allí sería complicado.
Java 21 es LTS, es la versión más probable de encontrar instalada, y
JavaFX 23 funciona sobre Java 21 e incluye las transiciones CSS.

**¿Por qué no se empaqueta Java dentro de la app?** Porque aumenta mucho
el peso (cada paquete llevaría su propio Java). La app se distribuye
como jar y necesita **Java 21 o superior instalado**. JavaFX sí va dentro
del jar (no hay que instalarlo). Antes de una demo en la universidad hay
que verificar `java -version` en esa PC (ver doc
[01](01_stack_arranque_multiplataforma.md), sección 6).

------------------------------------------------------------------------

# 3. Índice de documentos

  Doc                                                    Contenido
  ------------------------------------------------------ -----------------------------------------------------------
  [01 Stack, arquitectura y multiplataforma](01_stack_arranque_multiplataforma.md)   Dependencias, arranque con Spring, paquetes, Windows/Linux, empaquetado
  [02 Sistema de diseño y tokens](02_sistema_de_diseno_tokens.md)                     Colores, tipografía, espacios, tema claro/oscuro, archivos CSS
  [03 Animaciones](03_animaciones.md)                                                 Qué se anima, cómo, duraciones y reglas
  [04 Interacción y UX](04_interaccion_y_ux.md)                                       Búsqueda en vivo, filtros, paginación, formularios, feedback, atajos
  [05 Librería de componentes](05_componentes.md)                                     Catálogo completo de componentes y su API
  [06 Tablas y acciones por fila](06_tablas_y_acciones_por_fila.md)                   Estándar de tablas y definición tabla por tabla
  [07 Pantallas y plantillas](07_pantallas_y_plantillas.md)                           Diseño de cada pantalla según su propósito
  [08 Pendientes del sistema](08_pendientes_del_sistema.md)                           Todo lo que falta (etapas 7 a 13 y más)
  [09 Fases y tareas (índice)](09_fases_y_tareas.md)                                  Cómo trabajar una tarea, convenciones, checklist y datos del backend
  [09-1 Fase 0: base técnica](09-1_fase0_base_tecnica.md)                             Dependencias, arranque, tema, infraestructura, jars y scripts
  [09-2 Fase 1: diseño y componentes](09-2_fase1_diseno_y_componentes.md)             Tokens, Galería y cada componente con su API y comportamiento
  [09-3 Fase 2: shell, login e inicio](09-3_fase2_shell_login_inicio.md)              Login, sidebar, topbar, navegador, paleta, atajos, Inicio
  [09-4 Fase 3: pantallas existentes](09-4_fase3_pantallas_existentes.md)             Las 10 pantallas actuales, una por una, y eliminación de Swing
  [09-5 Fases 4 y 5: pendientes y cierre](09-5_fase4_5_pendientes_y_cierre.md)        Etapas 7–13 (backend + UI), jars finales, prueba en la universidad

Orden de lectura recomendado: README → 01 → 02 → 05 → 06 → 04 → 03 → 07
→ 09 y luego el 09-x de la fase en curso. El doc 08 se consulta al
llegar a las etapas pendientes.

------------------------------------------------------------------------

# 4. Reglas de oro (para personas y agentes de IA)

1.  **Nada de colores, tamaños de fuente ni sombras escritos a mano** en
    pantallas. Todo sale de los tokens (doc 02) o de un componente.
2.  **Nunca crear una tabla, un modal, un botón o un campo "a mano"** en
    una pantalla. Se usa el componente de la librería (doc 05). Si falta
    algo, se agrega **al componente**, no a la pantalla.
3.  **Toda llamada a un Controller va en segundo plano** con `Tareas`
    (doc 05). Nunca se bloquea el hilo de JavaFX.
4.  **La UI no tiene reglas de negocio.** Las validaciones definitivas,
    totales, stock y permisos los decide el Service. La UI solo ayuda
    (campo vacío, número inválido) y muestra lo que el Service responde.
5.  **La UI solo usa Controllers y DTOs.** Nunca Repository ni entidades
    (igual que hoy, doc 8 §4.1).
6.  **No hay botón "Buscar".** Búsqueda y filtros se aplican mientras se
    escribe o al cambiar (doc 04).
7.  **Acciones de fila definidas una sola vez** con `AccionFila<T>`; la
    tabla dibuja botones, menú "⋯", clic derecho y atajos (doc 06).
8.  **Cada pantalla usa la plantilla que corresponde a su propósito**
    (doc 07). No todas son "título + botones + tabla".
9.  **Toda pantalla tiene sus cuatro estados**: cargando, con datos,
    vacía y error.
10. **Debe correr en Windows y Linux**: rutas con `Path.of(...)`, fuente
    empaquetada, nada específico de un sistema operativo.
11. Los textos de la interfaz van **en español**, con tildes, y en
    tono claro y corto ("Guardar", "Categoría desactivada").
12. Antes de cerrar una tarea, revisar su **criterio de terminado** en el
    doc 09 y las historias de usuario relacionadas (doc
    `TAREASEMAN-10/historias_usuario_sem10.md`).

------------------------------------------------------------------------

# 5. Documentos existentes que este plan modifica

Al terminar la migración hay que actualizar:

-   **Doc 8** (arquitectura): Swing → JavaFX; §9 "Reglas para Swing" pasa
    a "Reglas para JavaFX" (`SwingWorker` → `Tareas`/`Task`).
-   **Doc 10** (estado de implementación): registrar las fases de este
    plan.
-   **Doc 11** (estructura de menús): agregar página **Inicio**, íconos
    por página y nuevo shell.
