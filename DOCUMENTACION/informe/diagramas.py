#!/usr/bin/env python3
"""Genera los diagramas del informe (SVG y PNG) en DOCUMENTACION/img/.

Uso (desde la raíz del repositorio):
    python3 DOCUMENTACION/informe/diagramas.py

Solo usa la biblioteca estándar; el PNG se obtiene con rsvg-convert (librsvg).
Los diagramas están dibujados para leerse en una hoja A4: el texto es grande
porque la figura se reduce al ancho de la página.
"""
import shutil
import subprocess
from html import escape
from pathlib import Path

IMG = Path(__file__).resolve().parent.parent / "img"
FUENTE = "Liberation Sans, Arial, sans-serif"

CAFE = "#5B3A21"
CAFE_MEDIO = "#8B5E34"
TEXTO = "#2B2118"
GRIS = "#6B6158"
LINEA = "#4A3B30"
FONDO = "#FFFFFF"

# Colores por módulo (relleno de cabecera, relleno de cuerpo)
MODULOS = {
    "seguridad": ("#5E6B7A", "#EEF1F4"),
    "catalogo": ("#B7791F", "#FBF3E4"),
    "inventario": ("#3F7D4E", "#EAF4EC"),
    "compras": ("#2F6690", "#E7F0F7"),
    "ventas": ("#8B5E34", "#F6EEE6"),
    "caja": ("#7A4E8C", "#F3ECF6"),
}


# ============================================================================ utilidades
class Svg:
    def __init__(self, ancho, alto):
        self.ancho, self.alto = ancho, alto
        self.partes = []

    def add(self, s):
        self.partes.append(s)

    def texto(self, x, y, lineas, tam=24, color=TEXTO, peso="normal", ancla="middle", alto_linea=None,
              cursiva=False):
        """Texto multilínea centrado verticalmente en y."""
        if isinstance(lineas, str):
            lineas = [lineas]
        alto_linea = alto_linea or tam * 1.25
        y0 = y - (len(lineas) - 1) * alto_linea / 2 + tam * 0.35
        estilo = "italic" if cursiva else "normal"
        for i, l in enumerate(lineas):
            self.add(f'<text x="{x:.1f}" y="{y0 + i * alto_linea:.1f}" font-family="{FUENTE}" '
                     f'font-size="{tam}" font-weight="{peso}" font-style="{estilo}" fill="{color}" '
                     f'text-anchor="{ancla}">{escape(l)}</text>')

    def rect(self, x, y, w, h, relleno, borde=LINEA, radio=10, grosor=2, guiones=None):
        g = f' stroke-dasharray="{guiones}"' if guiones else ""
        self.add(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{radio}" fill="{relleno}" '
                 f'stroke="{borde}" stroke-width="{grosor}"{g}/>')

    def linea(self, puntos, color=LINEA, grosor=2.4, guiones=None, flecha=True):
        d = " ".join(f"{'M' if i == 0 else 'L'}{x:.1f},{y:.1f}" for i, (x, y) in enumerate(puntos))
        g = f' stroke-dasharray="{guiones}"' if guiones else ""
        m = ' marker-end="url(#flecha)"' if flecha else ""
        self.add(f'<path d="{d}" fill="none" stroke="{color}" stroke-width="{grosor}"{g}{m}/>')

    def guardar(self, nombre):
        cab = (f'<svg xmlns="http://www.w3.org/2000/svg" width="{self.ancho}" height="{self.alto}" '
               f'viewBox="0 0 {self.ancho} {self.alto}">'
               '<defs><marker id="flecha" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="9" '
               f'markerHeight="9" orient="auto-start-reverse"><path d="M0,0 L12,6 L0,12 z" fill="{LINEA}"/>'
               f'</marker></defs><rect width="100%" height="100%" fill="{FONDO}"/>')
        svg = IMG / f"{nombre}.svg"
        svg.write_text(cab + "".join(self.partes) + "</svg>", encoding="utf-8")
        png = IMG / f"{nombre}.png"
        subprocess.run(["rsvg-convert", "-z", "1.5", "-o", str(png), str(svg)], check=True)
        svg.unlink()  # solo se versiona el PNG; el SVG se regenera con este script
        print("  ", png.name)


# ============================================================================ arquitectura
def arquitectura():
    s = Svg(1200, 1050)
    s.texto(420, 40, "Aplicación de escritorio (un proceso por caja)", tam=26, peso="bold", color=CAFE)
    capas = [
        ("Interfaz · JavaFX 23 + AtlantaFX", ["ui.shell, ui.modulos, ui.componentes", "Solo usa DTO; tareas largas en segundo plano"], "#F6EEE6"),
        ("Controller", ["Contrato de cada módulo", "Delega en el Service, sin reglas"], "#F3ECF6"),
        ("Service", ["Reglas de negocio · @Transactional", "Permisos por rol (SesionUsuario)"], "#FBF3E4"),
        ("Repository · Spring Data JPA", ["JPQL portable, sin SQL nativo", "Bloqueo de filas en ventas y compras"], "#E7F0F7"),
        ("Entity · JPA / Hibernate 7", ["Mapeo validado contra la BD", "(ddl-auto = validate)"], "#EAF4EC"),
    ]
    x, w, h, y = 60, 720, 128, 80
    for i, (titulo, det, color) in enumerate(capas):
        s.rect(x, y, w, h, color)
        s.texto(x + w / 2, y + 36, titulo, tam=27, peso="bold")
        s.texto(x + w / 2, y + 88, det, tam=22, color=GRIS, alto_linea=28)
        if i < len(capas) - 1:
            s.linea([(x + w / 2, y + h), (x + w / 2, y + h + 34)])
        y += h + 34
    # base de datos (cilindro)
    s.linea([(x + w / 2, y - 34), (x + w / 2, y - 4)])
    cx, cy, rw, rh, alto = x + w / 2, y + 26, 250, 26, 96
    s.add(f'<path d="M{cx - rw},{cy} L{cx - rw},{cy + alto} A{rw},{rh} 0 0 0 {cx + rw},{cy + alto} '
          f'L{cx + rw},{cy} A{rw},{rh} 0 0 0 {cx - rw},{cy} Z" fill="#EEF1F4" stroke="{LINEA}" stroke-width="2"/>')
    s.add(f'<ellipse cx="{cx}" cy="{cy}" rx="{rw}" ry="{rh}" fill="#EEF1F4" stroke="{LINEA}" stroke-width="2"/>')
    s.texto(cx, cy + 50, "H2 (archivo) o PostgreSQL", tam=26, peso="bold")
    s.texto(cx, cy + 88, "Esquema creado por Flyway (V1)", tam=22, color=GRIS)
    # Spring Boot (llave lateral)
    top, bot = 80 + 128 + 34, 80 + 4 * (128 + 34) + 128
    s.add(f'<path d="M48,{top} L30,{top} L30,{bot} L48,{bot}" fill="none" stroke="{CAFE_MEDIO}" stroke-width="3"/>')
    s.add(f'<text x="18" y="{(top + bot) / 2}" font-family="{FUENTE}" font-size="22" font-weight="bold" '
          f'fill="{CAFE_MEDIO}" text-anchor="middle" transform="rotate(-90 18 {(top + bot) / 2})">'
          'Spring Boot 4 · inyección, transacciones y configuración</text>')
    # columna derecha
    xr, wr = 830, 330
    s.rect(xr, 80, wr, 290, "#FFFFFF", borde=CAFE_MEDIO, guiones="8 6")
    s.texto(xr + wr / 2, 112, "shared (transversal)", tam=24, peso="bold", color=CAFE)
    s.texto(xr + wr / 2, 240, ["Excepciones de negocio", "Sesión y roles", "Validación de DTO",
                                "Almacén de archivos", "Enums y utilidades"], tam=22, alto_linea=38)
    s.rect(xr, 430, wr, 330, "#FFFFFF", borde=GRIS, guiones="8 6")
    s.texto(xr + wr / 2, 462, "Servicios externos", tam=24, peso="bold", color=CAFE)
    s.texto(xr + wr / 2, 462 + 34, "(opcionales)", tam=20, color=GRIS)
    s.rect(xr + 25, 530, wr - 50, 96, "#F6EEE6")
    s.texto(xr + wr / 2, 578, ["Factiliza", "consulta DNI / RUC"], tam=22)
    s.rect(xr + 25, 646, wr - 50, 96, "#F6EEE6")
    s.texto(xr + wr / 2, 694, ["Cloudflare R2", "o carpeta local"], tam=22)
    ys = 80 + 2 * (128 + 34) + 64
    s.linea([(780, ys), (805, ys), (805, 578), (xr + 25, 578)], guiones="7 5", grosor=2)
    s.linea([(805, 578), (805, 694), (xr + 25, 694)], guiones="7 5", grosor=2)
    s.linea([(780, ys - 20), (805, ys - 20), (805, 225), (xr, 225)], guiones="7 5", grosor=2)
    s.guardar("arquitectura")


# ============================================================================ integración
def integracion():
    s = Svg(1200, 830)
    s.rect(40, 24, 1120, 70, "#EEF1F4", borde=MODULOS["seguridad"][0])
    s.texto(600, 59, "Seguridad (transversal): cada operación valida el usuario y su rol", tam=24, peso="bold",
            color=MODULOS["seguridad"][0])
    W, H = 300, 116
    pos = {
        "terceros": (40, 160), "compras": (450, 160), "inventario": (860, 160),
        "config": (40, 420), "ventas": (450, 420), "catalogo": (860, 420),
        "caja": (40, 690), "reportes": (450, 690),
    }
    nodos = {
        "terceros": ("Terceros", "clientes y proveedores", "compras"),
        "compras": ("Compras", "borrador y confirmación", "compras"),
        "inventario": ("Inventario", "insumos, kardex, mermas", "inventario"),
        "config": ("Configuración", "medios de pago y cajas", "seguridad"),
        "ventas": ("Ventas (POS)", "venta, pagos y ticket", "ventas"),
        "catalogo": ("Catálogo", "productos y recetas", "catalogo"),
        "caja": ("Caja", "apertura, movimientos, cierre", "caja"),
        "reportes": ("Reportes e Inicio", "ventas, compras, inventario y caja", "ventas"),
    }
    for k, (x, y) in pos.items():
        t, sub, m = nodos[k]
        w = 710 if k == "reportes" else W
        s.rect(x, y, w, H, MODULOS[m][1], borde=MODULOS[m][0], grosor=2.5)
        s.texto(x + w / 2, y + 40, t, tam=27, peso="bold", color=MODULOS[m][0])
        s.texto(x + w / 2, y + 82, sub, tam=21, color=GRIS)

    def etiqueta(x, y, texto, ancla="middle"):
        s.texto(x, y, texto, tam=20, color=CAFE, ancla=ancla, cursiva=True)

    # Terceros -> Compras (proveedor)
    s.linea([(340, 200), (450, 200)]); etiqueta(395, 182, "proveedor")
    # Compras -> Inventario
    s.linea([(750, 200), (860, 200)]); etiqueta(805, 182, "entrada")
    etiqueta(805, 232, "y costo")
    # Inventario -> Catálogo (insumos para recetas)
    s.linea([(1010, 276), (1010, 420)]); etiqueta(1022, 335, "insumos", ancla="start")
    etiqueta(1022, 360, "de recetas", ancla="start")
    # Catálogo -> Ventas
    s.linea([(860, 470), (750, 470)]); etiqueta(805, 452, "precios")
    etiqueta(805, 500, "y recetas")
    # Ventas -> Inventario (salida por receta)
    s.linea([(700, 420), (700, 330), (900, 330), (900, 276)])
    etiqueta(790, 315, "salida por receta")
    # Terceros -> Ventas (cliente)
    s.linea([(190, 276), (190, 330), (395, 330), (395, 450), (450, 450)])
    etiqueta(300, 315, "cliente")
    # Configuración -> Ventas
    s.linea([(340, 495), (450, 495)]); etiqueta(395, 525, "medios")
    etiqueta(395, 550, "de pago")
    # Ventas -> Caja
    s.linea([(530, 536), (530, 610), (190, 610), (190, 690)])
    etiqueta(360, 595, "cobros en efectivo")
    # Ventas -> Reportes
    s.linea([(660, 536), (660, 690)]); etiqueta(672, 630, "ventas", ancla="start")
    # Caja -> Reportes
    s.linea([(340, 748), (450, 748)]); etiqueta(395, 730, "cuadre")
    # Inventario -> Reportes
    s.linea([(1160, 218), (1185, 218), (1185, 748), (1160, 748)])
    etiqueta(1175, 620, "stock y costo", ancla="end")
    s.guardar("integracion-modulos")


# ============================================================================ procesos
def proceso(nombre, carriles, pasos, aristas, ancho=1200):
    """Diagrama de carriles verticales. pasos: id -> (carril, fila, tipo, líneas)."""
    n = len(carriles)
    ancho_c = ancho / n
    cab, paso_y = 74, 150
    filas = max(p[1] for p in pasos.values()) + 1
    alto = cab + filas * paso_y + 30
    s = Svg(ancho, alto)
    for i, c in enumerate(carriles):
        s.rect(i * ancho_c + 6, 6, ancho_c - 12, alto - 12, "#FBF8F4" if i % 2 == 0 else "#FFFFFF",
               borde="#D9CFC5", radio=8, grosor=1.5)
        s.rect(i * ancho_c + 6, 6, ancho_c - 12, cab - 12, CAFE_MEDIO, borde=CAFE_MEDIO, radio=8)
        s.texto(i * ancho_c + ancho_c / 2, cab / 2, c, tam=26, peso="bold", color="#FFFFFF")
    geo = {}
    for k, (carril, fila, tipo, lineas) in pasos.items():
        cx = carril * ancho_c + ancho_c / 2
        cy = cab + fila * paso_y + paso_y / 2 + 4
        w, h = ancho_c - 50, 112
        if tipo == "decision":
            w, h = ancho_c - 36, 136
            s.add(f'<polygon points="{cx},{cy - h / 2} {cx + w / 2},{cy} {cx},{cy + h / 2} {cx - w / 2},{cy}" '
                  f'fill="#FFF6DA" stroke="{LINEA}" stroke-width="2"/>')
            s.texto(cx, cy, lineas, tam=21, alto_linea=25)
        else:
            relleno = {"inicio": "#EAF4EC", "fin": "#E7F0F7", "error": "#FBE9E7"}.get(tipo, "#FFFFFF")
            radio = h / 2 if tipo in ("inicio", "fin") else 10
            borde = "#B23B2E" if tipo == "error" else LINEA
            s.rect(cx - w / 2, cy - h / 2, w, h, relleno, borde=borde, radio=radio)
            s.texto(cx, cy, lineas, tam=22, alto_linea=27)
        geo[k] = (cx, cy, w, h)
    for a, b, etq in aristas:
        ax, ay, aw, ah = geo[a]
        bx, by, bw, bh = geo[b]
        if abs(ay - by) < 1:      # misma fila: horizontal
            sx = ax + aw / 2 if bx > ax else ax - aw / 2
            ex = bx - bw / 2 if bx > ax else bx + bw / 2
            pts = [(sx, ay), (ex, by)]
            lx, ly = (sx + ex) / 2, ay - 14
        elif abs(ax - bx) < 1:    # mismo carril: vertical
            pts = [(ax, ay + ah / 2), (bx, by - bh / 2)]
            lx, ly = ax + 14, ay + ah / 2 + 18
        else:                     # baja y cambia de carril
            ym = ay + ah / 2 + (by - bh / 2 - ay - ah / 2) / 2
            pts = [(ax, ay + ah / 2), (ax, ym), (bx, ym), (bx, by - bh / 2)]
            lx, ly = ax + 14, ay + ah / 2 + 18
        s.linea(pts)
        if etq:
            s.texto(lx, ly - (12 if abs(ay - by) < 1 else 0), etq, tam=21, peso="bold", color=CAFE,
                    ancla="middle" if abs(ay - by) < 1 else "start")
    s.guardar(nombre)


def procesos():
    proceso("proceso-ventas", ["Cliente", "Cajero", "Domina ERP"], {
        "a": (0, 0, "inicio", ["Llega y pide", "sus productos"]),
        "b": (1, 1, "tarea", ["Busca los productos (F3)", "y los agrega al carrito"]),
        "c": (2, 2, "tarea", ["Toma el precio vigente", "y calcula el total"]),
        "d": (1, 3, "tarea", ["Cobra (F2): medio de pago", "y monto recibido"]),
        "e": (2, 4, "decision", ["¿Caja abierta, vendible", "y stock suficiente?"]),
        "x": (1, 4, "error", ["Ve el motivo y corrige", "(nada se guarda)"]),
        "f": (2, 5, "tarea", ["Guarda la venta", "CONFIRMADA, pagos y vuelto"]),
        "g": (2, 6, "tarea", ["Descuenta los insumos de", "la receta y suma el", "efectivo esperado de caja"]),
        "h": (1, 7, "tarea", ["Entrega el ticket", "(PDF de 80 o 58 mm)"]),
        "i": (0, 8, "fin", ["Recibe su pedido", "y el ticket"]),
    }, [("a", "b", None), ("b", "c", None), ("c", "d", None), ("d", "e", None), ("e", "x", "No"),
        ("e", "f", "Sí"), ("f", "g", None), ("g", "h", None), ("h", "i", None)])

    proceso("proceso-compras", ["Proveedor", "Encargado de compras", "Domina ERP"], {
        "a": (1, 0, "inicio", ["Ve los insumos", "por reponer en Inicio"]),
        "b": (1, 1, "tarea", ["Registra la compra en", "borrador: proveedor,", "insumos, unidad y costo"]),
        "c": (2, 2, "tarea", ["Convierte a unidad base", "y calcula subtotales", "y total"]),
        "d": (0, 3, "tarea", ["Entrega los insumos", "y el comprobante"]),
        "e": (1, 4, "tarea", ["Adjunta el comprobante", "y confirma la compra"]),
        "f": (2, 5, "decision", ["¿Tiene líneas y", "unidades compatibles?"]),
        "x": (1, 5, "error", ["Corrige el borrador", "(sigue EN_PROCESO)"]),
        "g": (2, 6, "tarea", ["Sube el stock", "(ENTRADA_COMPRA) y", "recalcula el costo promedio"]),
        "h": (2, 7, "fin", ["Compra CONFIRMADA:", "ya no se edita"]),
    }, [("a", "b", None), ("b", "c", None), ("c", "d", None), ("d", "e", None), ("e", "f", None),
        ("f", "x", "No"), ("f", "g", "Sí"), ("g", "h", None)])


# ============================================================================ entidad-relación
def entidad_relacion():
    W, COLS = 1800, 6
    BW, PASO_X = 252, 296
    PASO_Y, CAB, LIN = 272, 36, 27
    s = Svg(W, 4 * PASO_Y + 10)

    ents = {
        "categoria_producto": ("catalogo", 0, 0, ["PK id_categoria", "UQ nombre", "estado"]),
        "producto": ("catalogo", 1, 0, ["PK id_producto", "FK id_categoria", "nombre", "tipo_producto"]),
        "unidad_medida": ("inventario", 2, 0, ["PK id_unidad", "UQ nombre", "magnitud", "factor_base"]),
        "compra": ("compras", 3, 0, ["PK id_compra", "FK id_proveedor", "FK id_usuario", "total", "estado"]),
        "proveedor": ("compras", 4, 0, ["PK id_proveedor", "UQ numero_documento", "nombre_razon_social"]),
        "caja": ("caja", 5, 1, ["PK id_caja", "UQ nombre", "estado"]),
        "receta": ("catalogo", 0, 1, ["PK id_receta", "FK id_variante (UQ)", "estado"]),
        "variante_producto": ("catalogo", 1, 1, ["PK id_variante", "FK id_producto", "FK id_insumo_reventa",
                                                 "nombre", "precio"]),
        "insumo": ("inventario", 2, 1, ["PK id_insumo", "FK id_unidad_base", "stock_actual", "stock_minimo",
                                        "costo_promedio"]),
        "detalle_compra": ("compras", 3, 1, ["PK id_detalle_compra", "FK id_compra", "FK id_insumo",
                                             "FK id_unidad_compra", "cantidad_base"]),
        "sesion_caja": ("caja", 4, 1, ["PK id_sesion_caja", "FK id_caja", "FK id_usuario_apertura",
                                       "FK id_usuario_cierre", "monto_esperado", "estado"]),
        "detalle_receta": ("catalogo", 0, 2, ["PK id_detalle_receta", "FK id_receta", "FK id_insumo",
                                              "cantidad"]),
        "movimiento_inventario": ("inventario", 2, 2, ["PK id_movimiento", "FK id_insumo", "FK id_usuario",
                                                       "FK id_compra", "FK id_venta", "tipo_movimiento"]),
        "venta": ("ventas", 3, 2, ["PK id_venta", "FK id_usuario", "FK id_cliente", "FK id_sesion_caja",
                                   "total", "estado"]),
        "pago": ("ventas", 4, 2, ["PK id_pago", "FK id_venta", "FK id_medio_pago", "monto", "vuelto"]),
        "movimiento_caja": ("caja", 5, 2, ["PK id_movimiento_caja", "FK id_sesion_caja", "FK id_usuario",
                                           "tipo", "monto"]),
        "rol": ("seguridad", 0, 3, ["PK id_rol", "UQ nombre", "estado"]),
        "usuario": ("seguridad", 1, 3, ["PK id_usuario", "FK id_rol", "UQ username", "password_hash"]),
        "detalle_venta": ("ventas", 2, 3, ["PK id_detalle_venta", "FK id_venta", "FK id_variante", "cantidad",
                                           "precio_unitario"]),
        "cliente": ("ventas", 3, 3, ["PK id_cliente", "tipo_cliente", "UQ numero_documento"]),
        "medio_pago": ("ventas", 4, 3, ["PK id_medio_pago", "UQ nombre", "tipo"]),
    }
    caja = {}
    for nombre, (mod, c, r, cols) in ents.items():
        x, y = 20 + c * PASO_X, 14 + r * PASO_Y
        h = CAB + len(cols) * LIN + 8
        caja[nombre] = (x, y, BW, h)
        cab_color, cuerpo = MODULOS[mod]
        s.rect(x, y, BW, h, cuerpo, borde=cab_color, radio=6, grosor=2)
        s.add(f'<path d="M{x},{y + CAB} L{x},{y + 6} Q{x},{y} {x + 6},{y} L{x + BW - 6},{y} '
              f'Q{x + BW},{y} {x + BW},{y + 6} L{x + BW},{y + CAB} Z" fill="{cab_color}"/>')
        s.texto(x + BW / 2, y + CAB / 2, nombre, tam=20, peso="bold", color="#FFFFFF")
        for i, col in enumerate(cols):
            yy = y + CAB + 4 + i * LIN + LIN / 2
            if col.startswith(("PK ", "FK ", "UQ ")):
                s.texto(x + 12, yy, col[:2], tam=15, peso="bold", color=cab_color, ancla="start")
                s.texto(x + 44, yy, col[3:], tam=19, ancla="start",
                        peso="bold" if col.startswith("PK") else "normal",
                        color=GRIS if col.startswith("UQ") else TEXTO)
            else:
                s.texto(x + 44, yy, col, tam=19, color=GRIS, ancla="start")

    def fila(nombre, i):
        x, y, w, h = caja[nombre]
        return y + CAB + 4 + i * LIN + LIN / 2

    def L(n):
        return caja[n][0]

    def R(n):
        return caja[n][0] + caja[n][2]

    def T(n):
        return caja[n][1]

    def B(n):
        return caja[n][1] + caja[n][3]

    def CX(n, d=0):
        return caja[n][0] + caja[n][2] / 2 + d

    def canal(c, d=0):  # x del canal entre la columna c y la c+1
        return 20 + c * PASO_X + BW + (PASO_X - BW) / 2 + d

    rels = [
        # (puntos desde la FK hasta la PK, opcional)
        ([(L("producto"), fila("producto", 1)), (R("categoria_producto"), fila("producto", 1))], False),
        ([(CX("variante_producto"), T("variante_producto")), (CX("variante_producto"), B("producto"))], False),
        ([(R("variante_producto"), fila("variante_producto", 2)), (L("insumo"), fila("variante_producto", 2))], True),
        ([(R("receta"), fila("receta", 1)), (L("variante_producto"), fila("receta", 1))], False),
        ([(CX("detalle_receta"), T("detalle_receta")), (CX("detalle_receta"), B("receta"))], False),
        ([(R("detalle_receta"), fila("detalle_receta", 2)), (canal(1, -6), fila("detalle_receta", 2)),
          (canal(1, -6), fila("insumo", 4)), (L("insumo"), fila("insumo", 4))], False),
        ([(CX("insumo"), T("insumo")), (CX("insumo"), B("unidad_medida"))], False),
        ([(L("detalle_compra"), fila("detalle_compra", 2)), (R("insumo"), fila("detalle_compra", 2))], False),
        ([(CX("detalle_compra"), T("detalle_compra")), (CX("detalle_compra"), B("compra"))], False),
        ([(L("detalle_compra") + 30, T("detalle_compra")), (L("detalle_compra") + 30, T("detalle_compra") - 28),
          (canal(2, -8), T("detalle_compra") - 28), (canal(2, -8), fila("unidad_medida", 2)),
          (R("unidad_medida"), fila("unidad_medida", 2))], False),
        ([(R("compra"), fila("compra", 1)), (L("proveedor"), fila("compra", 1))], False),
        ([(CX("movimiento_inventario"), T("movimiento_inventario")), (CX("movimiento_inventario"), B("insumo"))], False),
        ([(R("movimiento_inventario"), fila("movimiento_inventario", 3)), (canal(2, 8), fila("movimiento_inventario", 3)),
          (canal(2, 8), fila("compra", 3)), (L("compra"), fila("compra", 3))], True),
        ([(R("movimiento_inventario"), fila("movimiento_inventario", 4)), (L("venta"), fila("movimiento_inventario", 4))], True),
        ([(R("venta"), fila("venta", 3)), (canal(3), fila("venta", 3)), (canal(3), fila("sesion_caja", 1)),
          (L("sesion_caja"), fila("sesion_caja", 1))], False),
        ([(CX("venta"), B("venta")), (CX("venta"), T("cliente"))], True),
        ([(R("detalle_venta"), fila("detalle_venta", 1)), (canal(2, 8), fila("detalle_venta", 1)),
          (canal(2, 8), fila("venta", 5)), (L("venta"), fila("venta", 5))], False),
        ([(L("detalle_venta"), fila("detalle_venta", 2)), (canal(1, 8), fila("detalle_venta", 2)),
          (canal(1, 8), T("detalle_venta") - 40), (CX("variante_producto"), T("detalle_venta") - 40),
          (CX("variante_producto"), B("variante_producto"))], False),
        ([(L("pago"), fila("pago", 1)), (R("venta"), fila("pago", 1))], False),
        ([(CX("pago"), B("pago")), (CX("pago"), T("medio_pago"))], False),
        ([(R("sesion_caja"), fila("sesion_caja", 1)), (L("caja"), fila("sesion_caja", 1))], False),
        ([(CX("movimiento_caja"), T("movimiento_caja")), (CX("movimiento_caja"), B("caja"))], False),
        ([(L("usuario"), fila("usuario", 1)), (R("rol"), fila("usuario", 1))], False),
    ]

    def pata(p, q):
        """Pata de gallo en p (lado 'muchos'); q es el punto anterior del trazo."""
        dx, dy = p[0] - q[0], p[1] - q[1]
        n = (dx * dx + dy * dy) ** 0.5 or 1
        ux, uy = dx / n, dy / n
        bx, by = p[0] - ux * 16, p[1] - uy * 16
        px, py = -uy * 9, ux * 9
        for ex, ey in ((p[0] + px, p[1] + py), p, (p[0] - px, p[1] - py)):
            s.add(f'<line x1="{bx:.1f}" y1="{by:.1f}" x2="{ex:.1f}" y2="{ey:.1f}" stroke="{LINEA}" stroke-width="2"/>')

    def barra(p, q):
        dx, dy = p[0] - q[0], p[1] - q[1]
        n = (dx * dx + dy * dy) ** 0.5 or 1
        ux, uy = dx / n, dy / n
        cx, cy = p[0] - ux * 10, p[1] - uy * 10
        px, py = -uy * 9, ux * 9
        s.add(f'<line x1="{cx + px:.1f}" y1="{cy + py:.1f}" x2="{cx - px:.1f}" y2="{cy - py:.1f}" '
              f'stroke="{LINEA}" stroke-width="2.4"/>')

    for pts, opcional in rels:
        s.linea(pts, grosor=2, guiones="7 5" if opcional else None, flecha=False)
        pata(pts[0], pts[1])
        barra(pts[-1], pts[-2])

    # leyenda (casilla libre: columna 5, fila 3)
    x, y = 20 + 5 * PASO_X, 14 + 3 * PASO_Y
    s.texto(x, y + 12, "Leyenda", tam=20, peso="bold", ancla="start", color=CAFE)
    s.linea([(x + 6, y + 46), (x + 76, y + 46)], grosor=2, flecha=False)
    pata((x + 6, y + 46), (x + 76, y + 46)); barra((x + 76, y + 46), (x + 6, y + 46))
    s.texto(x + 88, y + 46, "muchos a uno", tam=18, ancla="start")
    s.linea([(x + 6, y + 76), (x + 76, y + 76)], grosor=2, guiones="7 5", flecha=False)
    s.texto(x + 88, y + 76, "FK opcional", tam=18, ancla="start")
    s.texto(x, y + 106, "UQ: valor único", tam=18, ancla="start")
    s.texto(x, y + 148, ["id_usuario* de compra, venta,", "sesión de caja y movimientos",
                         "referencian a usuario"], tam=17, ancla="start", color=GRIS, alto_linea=21)
    xm, ym = 20 + 4 * PASO_X - 10, 14 + 3 * PASO_Y + 150
    for i, (mod, (c1, c2)) in enumerate(MODULOS.items()):
        cx, cy = 20 + 2 * PASO_X + (i % 3) * 170 + 0, 14 + 4 * PASO_Y - 66 + (i // 3) * 30
        s.rect(cx, cy, 20, 20, c2, borde=c1, radio=4)
        nombre = {"catalogo": "Catálogo", "compras": "Compras"}.get(mod, mod.capitalize())
        s.texto(cx + 28, cy + 10, nombre, tam=17, ancla="start")
    s.guardar("modelo-entidad-relacion")


def main():
    if not shutil.which("rsvg-convert"):
        raise SystemExit("Falta rsvg-convert (paquete librsvg).")
    IMG.mkdir(exist_ok=True)
    print("Diagramas en", IMG)
    arquitectura()
    integracion()
    procesos()
    entidad_relacion()


if __name__ == "__main__":
    main()
