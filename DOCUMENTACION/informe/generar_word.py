#!/usr/bin/env python3
"""Genera el informe final en Word y PDF a partir de DOCUMENTACION/informe/informe.md.

Uso (desde la raíz del repositorio):
    python3 -m venv .venv
    .venv/bin/pip install -r DOCUMENTACION/informe/requirements.txt
    .venv/bin/python DOCUMENTACION/informe/generar_word.py

Salida (no se versiona): DOCUMENTACION/informe/salida/informe.docx y informe.pdf

Pasos:
  1. pandoc convierte el cuerpo del Markdown (sin la portada) a .docx con una
     plantilla de estilos propia (A4, Times New Roman, títulos, tablas).
  2. python-docx maqueta el documento: portada, índices, tablas, figuras,
     página horizontal para el modelo entidad-relación, encabezado y número de página.
  3. Si está instalado ONLYOFFICE, el documento se convierte a PDF para leer en
     qué página cae cada título, tabla y figura; se vuelve a generar con esos
     números en los índices y se deja también el PDF final. Sin ONLYOFFICE, los
     índices salen sin números (en Word: clic derecho > Actualizar campo no aplica;
     basta con regenerar en una PC que tenga ONLYOFFICE).

Marcas especiales en el Markdown:
  <!-- pagina-horizontal --> ... <!-- fin-pagina-horizontal -->
      lo que queda entre ambas va en páginas horizontales (A4 apaisado).
"""
import re
import shutil
import subprocess
import sys
import tempfile
from copy import deepcopy
from pathlib import Path

import pypandoc
from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK, WD_LINE_SPACING, WD_TAB_ALIGNMENT, WD_TAB_LEADER
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Emu, Pt, RGBColor

DOCS = Path(__file__).resolve().parent
ENTRADA = DOCS / "informe.md"
SALIDA = DOCS / "salida" / "informe.docx"
SALIDA_PDF = SALIDA.with_suffix(".pdf")
LOGO = DOCS.parent / "img" / "logo-upao.jpg"
X2T = Path("/opt/onlyoffice/desktopeditors/converter/x2t")
FUENTES_OO = Path.home() / ".local/share/onlyoffice/desktopeditors/data/fonts"

FUENTE = "Times New Roman"
FUENTE_CODIGO = "Courier New"
CAFE = RGBColor(0x5B, 0x3A, 0x21)
CAFE_MEDIO = RGBColor(0x8B, 0x5E, 0x34)
GRIS = RGBColor(0x59, 0x59, 0x59)
HEX_CAFE, HEX_CABECERA = "5B3A21", "F1E6DA"
MARGEN = Cm(2.5)
ANCHO_TEXTO = Cm(21 - 2 * 2.5)
ANCHO_MAX_FIG, ALTO_MAX_FIG = Cm(15.5), Cm(20.5)
ANCHO_MAX_HORIZ, ALTO_MAX_HORIZ = Cm(24.7), Cm(14.3)

MARCA_INICIO, MARCA_FIN = "@@PAGINA_HORIZONTAL_INICIO@@", "@@PAGINA_HORIZONTAL_FIN@@"

PORTADA = {
    "universidad": "UNIVERSIDAD PRIVADA ANTENOR ORREGO",
    "facultad": "FACULTAD DE INGENIERÍA",
    "escuela": "Escuela Profesional de Ingeniería de Sistemas e Inteligencia Artificial",
    "tipo": "INFORME FINAL DEL PROYECTO ERP",
    "titulo": "“Domina ERP: sistema de planificación de recursos empresariales para la cafetería "
              "Domina (MAGNO CAFE S.A.C.)”",
    "curso": "Sistemas Empresariales (NRC 4990)",
    "docente": "Baylon Carranza, Jorge",
    "integrantes": ["Alva Alvarez, Camila Luciana", "Cipriano Gómez, Alison",
                    "Cusquisiban Alcantara, Josue", "Ibañez Araujo, Luis Piero"],
    "lugar": "Trujillo – Perú",
    "periodo": "Diciembre de 2026",
}
ENCABEZADO = "Domina ERP · Informe final · Sistemas Empresariales"
PRIMER_TITULO = "# 1. Introducción"


# =============================================================================== utilidades XML
def _el(tag, **attrs):
    e = OxmlElement(tag)
    for k, v in attrs.items():
        e.set(qn(k), str(v))
    return e


def fuente_estilo(estilo, nombre=FUENTE, tam=None, negrita=None, cursiva=None, color=None):
    estilo.font.name = nombre
    rpr = estilo.element.get_or_add_rPr()
    rf = rpr.find(qn("w:rFonts"))
    if rf is None:
        rf = _el("w:rFonts")
        rpr.insert(0, rf)
    for a in ("w:ascii", "w:hAnsi", "w:cs", "w:eastAsia"):
        rf.set(qn(a), nombre)
    for a in ("w:asciiTheme", "w:hAnsiTheme", "w:cstheme", "w:eastAsiaTheme"):
        rf.attrib.pop(qn(a), None)
    if tam is not None:
        estilo.font.size = Pt(tam)
    if negrita is not None:
        estilo.font.bold = negrita
    if cursiva is not None:
        estilo.font.italic = cursiva
    if color is not None:
        estilo.font.color.rgb = color


def parrafo_estilo(estilo, alin=None, antes=None, despues=None, inter=None, con_siguiente=None, salto_antes=None):
    pf = estilo.paragraph_format
    if alin is not None:
        pf.alignment = alin
    if antes is not None:
        pf.space_before = Pt(antes)
    if despues is not None:
        pf.space_after = Pt(despues)
    if inter is not None:
        pf.line_spacing_rule = WD_LINE_SPACING.MULTIPLE
        pf.line_spacing = inter
    if con_siguiente is not None:
        pf.keep_with_next = con_siguiente
    if salto_antes is not None:
        pf.page_break_before = salto_antes


def estilo(doc, nombre, base="Normal"):
    try:
        return doc.styles[nombre]
    except KeyError:
        e = doc.styles.add_style(nombre, 1)
        e.base_style = doc.styles[base]
        return e


def campo(parrafo, instr, texto=""):
    """Inserta un campo de Word (PAGE...) con un resultado visible."""
    r1 = parrafo.add_run()
    r1._element.append(_el("w:fldChar", **{"w:fldCharType": "begin"}))
    r2 = parrafo.add_run()
    it = _el("w:instrText")
    it.set(qn("xml:space"), "preserve")
    it.text = f" {instr} "
    r2._element.append(it)
    r3 = parrafo.add_run()
    r3._element.append(_el("w:fldChar", **{"w:fldCharType": "separate"}))
    r4 = parrafo.add_run(texto)
    r5 = parrafo.add_run()
    r5._element.append(_el("w:fldChar", **{"w:fldCharType": "end"}))
    return [r1, r2, r3, r4, r5]


# =============================================================================== 1. plantilla
def plantilla(ruta):
    """reference.docx de pandoc con estilos propios (A4, Times New Roman, títulos en café)."""
    with open(ruta, "wb") as f:
        f.write(subprocess.run([pypandoc.get_pandoc_path(), "--print-default-data-file", "reference.docx"],
                               capture_output=True, check=True).stdout)
    doc = Document(ruta)
    sec = doc.sections[0]
    sec.page_width, sec.page_height = Cm(21), Cm(29.7)
    for lado in ("top_margin", "bottom_margin", "left_margin", "right_margin"):
        setattr(sec, lado, MARGEN)
    sec.header_distance = sec.footer_distance = Cm(1.25)

    st = doc.styles
    fuente_estilo(st["Normal"], tam=12)
    parrafo_estilo(st["Normal"], despues=0, inter=1.15)
    defaults = doc.styles.element.find(qn("w:docDefaults"))
    rpr = defaults.find(qn("w:rPrDefault")).find(qn("w:rPr"))
    for l in rpr.findall(qn("w:lang")):
        rpr.remove(l)
    rpr.append(_el("w:lang", **{"w:val": "es-PE", "w:eastAsia": "es-PE", "w:bidi": "ar-SA"}))

    for n in ("Body Text", "First Paragraph"):
        fuente_estilo(st[n], tam=12)
        parrafo_estilo(st[n], alin=WD_ALIGN_PARAGRAPH.JUSTIFY, antes=0, despues=8, inter=1.15)
    fuente_estilo(st["Compact"], tam=12)
    parrafo_estilo(st["Compact"], alin=WD_ALIGN_PARAGRAPH.JUSTIFY, antes=0, despues=4, inter=1.15)
    if "Block Text" in [s.name for s in st]:
        fuente_estilo(st["Block Text"], tam=11.5, cursiva=True, color=CAFE)
        parrafo_estilo(st["Block Text"], alin=WD_ALIGN_PARAGRAPH.CENTER, antes=6, despues=10, inter=1.15)

    for n, tam, color, antes, despues in (("Heading 1", 17, CAFE, 0, 18), ("Heading 2", 14, CAFE_MEDIO, 18, 8),
                                          ("Heading 3", 12.5, CAFE_MEDIO, 14, 6)):
        fuente_estilo(st[n], tam=tam, negrita=True, cursiva=False, color=color)
        parrafo_estilo(st[n], alin=WD_ALIGN_PARAGRAPH.LEFT, antes=antes, despues=despues, inter=1.0,
                       con_siguiente=True, salto_antes=(n == "Heading 1"))
    ppr = st["Heading 1"].element.get_or_add_pPr()
    bdr = _el("w:pBdr")
    bdr.append(_el("w:bottom", **{"w:val": "single", "w:sz": 8, "w:space": 6, "w:color": HEX_CAFE}))
    ppr.append(bdr)

    for n in ("Source Code", "Verbatim Char"):
        if n in [s.name for s in st]:
            fuente_estilo(st[n], nombre=FUENTE_CODIGO, tam=9.5)
    if "Hyperlink" in [s.name for s in st]:
        st["Hyperlink"].font.color.rgb = CAFE_MEDIO

    t = estilo(doc, "Titulo Tabla")
    fuente_estilo(t, tam=10.5, color=CAFE)
    parrafo_estilo(t, alin=WD_ALIGN_PARAGRAPH.LEFT, antes=10, despues=4, inter=1.0, con_siguiente=True)
    f = estilo(doc, "Pie Figura")
    fuente_estilo(f, tam=10, cursiva=True, color=GRIS)
    parrafo_estilo(f, alin=WD_ALIGN_PARAGRAPH.CENTER, antes=4, despues=14, inter=1.0)
    c = estilo(doc, "Celda")
    fuente_estilo(c, tam=10)
    parrafo_estilo(c, alin=WD_ALIGN_PARAGRAPH.LEFT, antes=0, despues=0, inter=1.0)
    ti = estilo(doc, "Titulo Indice")
    fuente_estilo(ti, tam=17, negrita=True, color=CAFE)
    parrafo_estilo(ti, alin=WD_ALIGN_PARAGRAPH.LEFT, antes=0, despues=16, inter=1.0)
    for nivel, sangria, negrita in ((1, 0, True), (2, 0.6, False), (3, 1.2, False), (4, 0, False)):
        e = estilo(doc, f"Entrada Indice {nivel}")
        fuente_estilo(e, tam=11 if nivel != 4 else 10.5, negrita=negrita)
        parrafo_estilo(e, alin=WD_ALIGN_PARAGRAPH.LEFT, antes=6 if nivel == 1 else 1, despues=1, inter=1.0)
        e.paragraph_format.left_indent = Cm(sangria)
        e.paragraph_format.tab_stops.add_tab_stop(ANCHO_TEXTO, WD_TAB_ALIGNMENT.RIGHT, WD_TAB_LEADER.DOTS)
    r = estilo(doc, "Referencia")
    fuente_estilo(r, tam=12)
    parrafo_estilo(r, alin=WD_ALIGN_PARAGRAPH.LEFT, antes=0, despues=8, inter=1.15)
    r.paragraph_format.left_indent = Cm(1.27)
    r.paragraph_format.first_line_indent = Cm(-1.27)
    doc.save(ruta)


# =============================================================================== 2. pandoc
def cuerpo_markdown():
    """Markdown sin la portada (la portada del Word se arma con python-docx) y con las marcas
    de página horizontal convertidas en párrafos que luego se reemplazan por saltos de sección."""
    md = ENTRADA.read_text(encoding="utf-8")
    md = md[md.index(PRIMER_TITULO):]
    md = md.replace("<!-- pagina-horizontal -->", MARCA_INICIO)
    return md.replace("<!-- fin-pagina-horizontal -->", MARCA_FIN)


def convertir(ref, destino):
    pypandoc.convert_text(cuerpo_markdown(), "docx", format="gfm", outputfile=str(destino),
                          extra_args=[f"--reference-doc={ref}", f"--resource-path={DOCS}", "-M", "lang=es-PE"],
                          cworkdir=str(DOCS))


# =============================================================================== 3. maquetación
def es_imagen(p):
    return bool(p._element.xpath(".//w:drawing"))


def texto_runs(p, partes):
    """Reemplaza el contenido de un párrafo por runs [(texto, negrita, cursiva)]."""
    for r in list(p._element):
        if r.tag in (qn("w:r"), qn("w:hyperlink")):
            p._element.remove(r)
    for t, b, i in partes:
        run = p.add_run(t)
        run.bold, run.italic = b, i


def anchos_columnas(tabla):
    """Reparto de anchos como en un navegador: cada columna tiene un ancho mínimo (su palabra más
    larga) y uno natural (su texto más largo en una línea). Si los naturales caben se usan; si no,
    cada columna recibe su mínimo más una parte del espacio libre según lo que le falta."""
    car, pad = Cm(0.175), Cm(0.36)
    filas = [[c.text.strip() for c in f.cells] for f in tabla.rows]
    ncol = max(len(f) for f in filas)
    minimos, naturales = [], []
    for j in range(ncol):
        col = [f[j] for f in filas if j < len(f)]
        palabra = max(len(w) for x in col for w in (x.split() or [""]))
        palabra = max(palabra, max((len(w) for w in col[0].split()), default=0) * 1.1)
        minimos.append(min(car * palabra * 1.18 + pad, Cm(4.3)))
        naturales.append(max(car * min(max(len(x) for x in col), 150) + pad, minimos[-1]))
    W = ANCHO_TEXTO
    if sum(naturales) <= W:
        sobra = W - sum(naturales)
        return [int(n + sobra * n / sum(naturales)) for n in naturales]
    if sum(minimos) >= W:
        return [int(W * m / sum(minimos)) for m in minimos]
    falta = [n - m for n, m in zip(naturales, minimos)]
    libre = W - sum(minimos)
    return [int(m + libre * f / sum(falta)) for m, f in zip(minimos, falta)]


def bordes_tabla(tabla):
    tblPr = tabla._tbl.tblPr
    for v in tblPr.findall(qn("w:tblBorders")):
        tblPr.remove(v)
    b = _el("w:tblBorders")
    for lado, sz, color in (("top", 12, HEX_CAFE), ("bottom", 12, HEX_CAFE), ("insideH", 4, "D9CFC5"),
                            ("left", 0, "auto"), ("right", 0, "auto"), ("insideV", 0, "auto")):
        b.append(_el(f"w:{lado}", **{"w:val": "single" if sz else "nil", "w:sz": sz, "w:space": 0,
                                     "w:color": color}))
    tblPr.append(b)
    for v in tblPr.findall(qn("w:tblCellMar")):
        tblPr.remove(v)
    mar = _el("w:tblCellMar")
    for lado, v in (("top", 50), ("bottom", 50), ("left", 100), ("right", 100)):
        mar.append(_el(f"w:{lado}", **{"w:w": v, "w:type": "dxa"}))
    tblPr.append(mar)


def maquetar_tabla(doc, tabla):
    tabla.alignment = WD_TABLE_ALIGNMENT.CENTER
    tblPr = tabla._tbl.tblPr
    for v in tblPr.findall(qn("w:tblW")) + tblPr.findall(qn("w:tblLayout")) + tblPr.findall(qn("w:tblLook")):
        tblPr.remove(v)
    tblPr.append(_el("w:tblW", **{"w:w": ANCHO_TEXTO.twips, "w:type": "dxa"}))
    tblPr.append(_el("w:tblLayout", **{"w:type": "fixed"}))
    bordes_tabla(tabla)
    anchos = anchos_columnas(tabla)
    grid = tabla._tbl.tblGrid
    for g, w in zip(grid.findall(qn("w:gridCol")), anchos):
        g.set(qn("w:w"), str(int(w / 635)))
    centradas = []
    for j in range(len(anchos)):
        valores = [f.cells[j].text.strip() for f in tabla.rows[1:] if j < len(f.cells)]
        numerica = all(re.fullmatch(r"[\d\s.,%±+\-–—≈<>=/]*", v) for v in valores)
        si_no = all(v in ("Sí", "—", "No") for v in valores)
        centradas.append(bool(valores) and (numerica or si_no))
    for i, fila in enumerate(tabla.rows):
        trPr = fila._tr.get_or_add_trPr()
        trPr.append(_el("w:cantSplit"))
        if i == 0:
            trPr.append(_el("w:tblHeader"))
        for j, celda in enumerate(fila.cells):
            celda.width = anchos[j] if j < len(anchos) else celda.width
            tcPr = celda._tc.get_or_add_tcPr()
            if i == 0:
                tcPr.append(_el("w:shd", **{"w:val": "clear", "w:color": "auto", "w:fill": HEX_CABECERA}))
            tcPr.append(_el("w:vAlign", **{"w:val": "center"}))
            for p in celda.paragraphs:
                p.style = doc.styles["Celda"]
                pf = p.paragraph_format
                if i == 0:
                    for r in p.runs:
                        r.bold = True
                    pf.alignment = WD_ALIGN_PARAGRAPH.CENTER if centradas[j] else WD_ALIGN_PARAGRAPH.LEFT
                elif centradas[j]:
                    pf.alignment = WD_ALIGN_PARAGRAPH.CENTER
                elif pf.alignment in (None, WD_ALIGN_PARAGRAPH.JUSTIFY):
                    pf.alignment = WD_ALIGN_PARAGRAPH.LEFT
                for r in p.runs:
                    codigo = r.style is not None and r.style.name == "Verbatim Char"
                    r.font.size = Pt(8.5) if codigo else Pt(10)
    sig = tabla._tbl.getnext()
    if sig is not None and sig.tag == qn("w:p"):
        from docx.text.paragraph import Paragraph
        Paragraph(sig, tabla._parent).paragraph_format.space_before = Pt(12)


def seccion(base_sectPr, horizontal, primera_distinta):
    """Copia de las propiedades de sección del documento, en vertical u horizontal."""
    s = deepcopy(base_sectPr)
    pg = s.find(qn("w:pgSz"))
    ancho, alto = Cm(21).twips, Cm(29.7).twips
    if horizontal:
        ancho, alto = alto, ancho
        pg.set(qn("w:orient"), "landscape")
    else:
        pg.attrib.pop(qn("w:orient"), None)
    pg.set(qn("w:w"), str(ancho))
    pg.set(qn("w:h"), str(alto))
    for t in s.findall(qn("w:titlePg")):
        s.remove(t)
    if primera_distinta:
        s.append(_el("w:titlePg"))
    for t in s.findall(qn("w:type")):
        s.remove(t)
    return s


def paginas_horizontales(doc):
    """Convierte las marcas en saltos de sección; devuelve los elementos que quedan apaisados."""
    cuerpo = doc.element.body
    hijos = list(cuerpo)
    apaisados = set()
    dentro = False
    for el in hijos:
        texto = "".join(el.itertext()) if el.tag == qn("w:p") else ""
        if MARCA_INICIO in texto:
            dentro = True
        elif MARCA_FIN in texto:
            dentro = False
        elif dentro:
            apaisados.add(el)
    return apaisados


def aplicar_secciones(doc):
    """Tras armar portada e índices: la marca de inicio cierra una sección vertical (la primera,
    con portada sin encabezado) y la de fin cierra la sección horizontal."""
    cuerpo = doc.element.body
    base = cuerpo.find(qn("w:sectPr"))
    primera = True
    for el in list(cuerpo):
        if el.tag != qn("w:p"):
            continue
        texto = "".join(el.itertext())
        if MARCA_INICIO in texto or MARCA_FIN in texto:
            horizontal = MARCA_FIN in texto
            for r in el.findall(qn("w:r")):
                el.remove(r)
            ppr = el.find(qn("w:pPr"))
            if ppr is None:
                ppr = _el("w:pPr")
                el.insert(0, ppr)
            for e in list(ppr):
                if e.tag in (qn("w:spacing"), qn("w:pStyle")):
                    ppr.remove(e)
            ppr.append(_el("w:spacing", **{"w:before": 0, "w:after": 0, "w:line": 20, "w:lineRule": "exact"}))
            ppr.append(seccion(base, horizontal, primera_distinta=primera))
            primera = False
    if not primera:   # la última sección ya no empieza con la portada
        for t in base.findall(qn("w:titlePg")):
            base.remove(t)


def maquetar_cuerpo(doc):
    ps = doc.paragraphs
    for k, p in enumerate(ps):
        txt = p.text.strip()
        m_tab = re.match(r"^(Tabla \d+\.)\s*(.*)$", txt)
        m_fig = re.match(r"^(Figura \d+\.)\s*(.*)$", txt, re.S)
        if m_tab and not es_imagen(p):
            p.style = doc.styles["Titulo Tabla"]
            texto_runs(p, [(m_tab.group(1) + " ", True, False), (m_tab.group(2), False, True)])
        elif m_fig and k > 0 and es_imagen(ps[k - 1]):
            p.style = doc.styles["Pie Figura"]
            texto_runs(p, [(m_fig.group(1) + " ", True, True), (m_fig.group(2), False, True)])
            img = ps[k - 1]
            img.alignment = WD_ALIGN_PARAGRAPH.CENTER
            img.paragraph_format.keep_with_next = True
            img.paragraph_format.space_before = Pt(10)
            img.paragraph_format.space_after = Pt(0)
            img.paragraph_format.first_line_indent = Cm(0)
    apaisados = paginas_horizontales(doc)
    ids_horizontales = {d.get("id") for el in apaisados for d in el.iter(qn("wp:docPr"))}
    for s in doc.inline_shapes:
        w, h = s.width, s.height
        horizontal = s._inline.docPr.get("id") in ids_horizontales
        mw, mh = (ANCHO_MAX_HORIZ, ALTO_MAX_HORIZ) if horizontal else (ANCHO_MAX_FIG, ALTO_MAX_FIG)
        # pandoc ya ajustó la imagen al ancho vertical; en página horizontal se amplía
        f = min(mw / w, mh / h) if horizontal else min(mw / w, mh / h, 1.0)
        s.width, s.height = Emu(int(w * f)), Emu(int(h * f))
    for t in doc.tables:
        maquetar_tabla(doc, t)
    # referencias: sin viñetas, con sangría francesa
    en_refs = False
    for p in doc.paragraphs:
        if p.style.name.startswith("Heading 1"):
            en_refs = "Referencias" in p.text
            continue
        if en_refs and p.text.strip():
            ppr = p._element.get_or_add_pPr()
            for n in ppr.findall(qn("w:numPr")):
                ppr.remove(n)
            p.style = doc.styles["Referencia"]
            p.paragraph_format.left_indent = Cm(1.27)
            p.paragraph_format.first_line_indent = Cm(-1.27)
    # listas: algo de aire entre ítems
    for p in doc.paragraphs:
        if p._element.pPr is not None and p._element.pPr.numPr is not None and p.style.name != "Referencia":
            p.paragraph_format.space_after = Pt(4)
    # bloques de código: fondo suave y sin cortar entre páginas
    for p in doc.paragraphs:
        if p.style.name == "Source Code":
            ppr = p._element.get_or_add_pPr()
            ppr.append(_el("w:shd", **{"w:val": "clear", "w:color": "auto", "w:fill": "F7F3EE"}))
            p.paragraph_format.keep_together = True
            p.paragraph_format.space_before = Pt(6)
            p.paragraph_format.space_after = Pt(10)


# =============================================================================== 4. portada e índices
def parrafo_nuevo(doc, ancla, texto="", estilo_nombre="Normal", alin=WD_ALIGN_PARAGRAPH.CENTER, tam=12,
                  negrita=False, cursiva=False, color=None, antes=0, despues=0):
    p = doc.add_paragraph(style=estilo_nombre)
    ancla.addprevious(p._element)
    p.alignment = alin
    p.paragraph_format.space_before, p.paragraph_format.space_after = Pt(antes), Pt(despues)
    if texto:
        lineas = texto.split("\n")
        for i, linea in enumerate(lineas):
            r = p.add_run(linea)
            r.bold, r.italic, r.font.size = negrita, cursiva, Pt(tam)
            if color:
                r.font.color.rgb = color
            if i < len(lineas) - 1:
                r.add_break()
    return p


def salto_pagina(doc, ancla):
    p = doc.add_paragraph()
    ancla.addprevious(p._element)
    p.add_run().add_break(WD_BREAK.PAGE)
    return p


def portada(doc, ancla):
    d = PORTADA
    parrafo_nuevo(doc, ancla, d["universidad"], tam=18, negrita=True, color=CAFE, despues=4)
    parrafo_nuevo(doc, ancla, d["facultad"], tam=13, negrita=True, despues=2)
    parrafo_nuevo(doc, ancla, d["escuela"], tam=12, despues=30)
    p = parrafo_nuevo(doc, ancla, despues=24)
    p.add_run().add_picture(str(LOGO), width=Cm(5.2))
    parrafo_nuevo(doc, ancla, d["tipo"], tam=13, negrita=True, color=CAFE_MEDIO, despues=10)
    parrafo_nuevo(doc, ancla, d["titulo"], tam=16, negrita=True, color=CAFE, despues=30)
    for etiqueta, valor in (("Curso", d["curso"]), ("Docente", d["docente"])):
        p = parrafo_nuevo(doc, ancla, despues=4)
        r = p.add_run(f"{etiqueta}: ")
        r.bold, r.font.size = True, Pt(12)
        p.add_run(valor).font.size = Pt(12)
    parrafo_nuevo(doc, ancla, "Integrantes:", tam=12, negrita=True, antes=20, despues=4)
    for n in d["integrantes"]:
        parrafo_nuevo(doc, ancla, n, tam=12, despues=1)
    parrafo_nuevo(doc, ancla, d["lugar"], tam=12, antes=36, despues=2)
    parrafo_nuevo(doc, ancla, d["periodo"], tam=12, negrita=True)


def entradas(doc):
    """Títulos (niveles 1–3) con su marcador, y títulos de tablas y figuras."""
    titulos, tablas, figuras = [], [], []
    for p in doc.paragraphs:
        n = p.style.name
        if n.startswith("Heading ") and n[-1] in "123":
            bm = p._element.xpath(".//w:bookmarkStart/@w:name")
            titulos.append((int(n[-1]), p.text.strip(), bm[0] if bm else None))
        elif n == "Titulo Tabla":
            tablas.append((4, p.text.strip(), None))
        elif n == "Pie Figura":
            figuras.append((4, p.text.strip(), None))
    return titulos, tablas, figuras


def titulos_cortos_figuras():
    """Título corto de cada figura, tomado del texto alternativo de la imagen en el Markdown."""
    md = ENTRADA.read_text(encoding="utf-8")
    return {m.group(1): m.group(0)[2:].split("](")[0] for m in re.finditer(r"!\[(Figura \d+\.)[^\]]*\]\(", md)}


def entrada_indice(doc, ancla, nivel, texto, marcador, pagina):
    p = doc.add_paragraph(style=f"Entrada Indice {nivel}")
    ancla.addprevious(p._element)
    m = re.match(r"^(Figura \d+\.)", texto)
    if m:
        texto = titulos_cortos_figuras().get(m.group(1), texto)
    contenedor = p._element
    if marcador:
        h = _el("w:hyperlink", **{"w:anchor": marcador, "w:history": 1})
        p._element.append(h)
        contenedor = h
    for t in (texto, "\t", str(pagina) if pagina else ""):
        r = OxmlElement("w:r")
        tt = OxmlElement("w:t")
        tt.set(qn("xml:space"), "preserve")
        tt.text = t
        r.append(tt)
        contenedor.append(r)


def indices(doc, ancla, paginas):
    titulos, tablas, figuras = entradas(doc)
    for titulo, lista in (("Índice", titulos), ("Índice de tablas", tablas), ("Índice de figuras", figuras)):
        p = doc.add_paragraph(style="Titulo Indice")
        ancla.addprevious(p._element)
        p.add_run(titulo)
        for nivel, texto, bm in lista:
            entrada_indice(doc, ancla, nivel, texto, bm, paginas.get(texto, "00" if paginas is not None else ""))
        if titulo != "Índice de figuras":   # el capítulo 1 ya empieza en página nueva
            salto_pagina(doc, ancla)
    return titulos + tablas + figuras


def encabezado_y_pie(doc):
    sec = doc.sections[0]
    sec.different_first_page_header_footer = True
    hp = sec.header.paragraphs[0]
    hp.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    r = hp.add_run(ENCABEZADO)
    r.font.size, r.italic, r.font.color.rgb = Pt(9), True, GRIS
    ppr = hp._element.get_or_add_pPr()
    bdr = _el("w:pBdr")
    bdr.append(_el("w:bottom", **{"w:val": "single", "w:sz": 4, "w:space": 4, "w:color": "BFBFBF"}))
    ppr.append(bdr)
    fp = sec.footer.paragraphs[0]
    fp.alignment = WD_ALIGN_PARAGRAPH.CENTER
    for r in campo(fp, "PAGE", "1"):
        r.font.size = Pt(10)


def construir(ref, destino, paginas):
    with tempfile.TemporaryDirectory() as tmp:
        base = Path(tmp) / "cuerpo.docx"
        convertir(ref, base)
        doc = Document(base)
    maquetar_cuerpo(doc)
    primero = doc.paragraphs[0]._element            # título "1. Introducción"
    portada(doc, primero)
    salto_pagina(doc, primero)
    todas = indices(doc, primero, paginas)
    encabezado_y_pie(doc)
    aplicar_secciones(doc)
    doc.core_properties.title = "Domina ERP · Informe final"
    doc.core_properties.author = ", ".join(PORTADA["integrantes"])
    doc.core_properties.language = "es-PE"
    destino.parent.mkdir(parents=True, exist_ok=True)
    doc.save(destino)
    return todas


# =============================================================================== 5. PDF y números de página
def a_pdf(docx, pdf):
    if not X2T.exists():
        return False
    with tempfile.TemporaryDirectory() as tmp:
        params = Path(tmp) / "params.xml"
        params.write_text(f"""<?xml version="1.0" encoding="utf-8"?>
<TaskQueueDataConvert><m_sFileFrom>{docx}</m_sFileFrom><m_sFileTo>{pdf}</m_sFileTo>
<m_nFormatTo>513</m_nFormatTo><m_sAllFontsPath>{FUENTES_OO / 'AllFonts.js'}</m_sAllFontsPath>
<m_sFontDir>{FUENTES_OO}</m_sFontDir><m_sTempDir>{tmp}</m_sTempDir></TaskQueueDataConvert>""")
        subprocess.run([str(X2T), str(params)], cwd=X2T.parent, capture_output=True, timeout=300)
    return Path(pdf).exists()


def normalizar(t):
    return re.sub(r"[^\wáéíóúñü]+", "", t.lower())


def paginas_desde_pdf(pdf, todas):
    """Página en la que aparece cada título, tabla y figura (después de los índices)."""
    import pypdf
    lector = pypdf.PdfReader(pdf)
    enc = normalizar(ENCABEZADO)
    textos = [re.sub(r"^\d+", "", normalizar(pg.extract_text() or "").removeprefix(enc)) for pg in lector.pages]
    inicio = next(i for i, t in enumerate(textos) if i > 0 and t.startswith("introducción"))
    paginas, desde = {}, inicio
    for nivel, texto, _ in todas:
        clave = re.sub(r"^\d+", "", normalizar(texto))[:60]
        buscar = desde if nivel < 4 else inicio
        for i in range(buscar, len(textos)):
            if clave in textos[i]:
                paginas[texto] = i + 1
                if nivel < 4:
                    desde = i
                break
    return paginas


def main():
    with tempfile.TemporaryDirectory() as tmp:
        ref = Path(tmp) / "reference.docx"
        plantilla(ref)
        if not X2T.exists():
            construir(ref, SALIDA, None)
            print(f"Generado {SALIDA} sin números de página en los índices (no se encontró ONLYOFFICE).")
            return
        borrador, pdf = Path(tmp) / "borrador.docx", Path(tmp) / "borrador.pdf"
        todas = construir(ref, borrador, {})
        if not a_pdf(borrador, pdf):
            sys.exit("No se pudo convertir a PDF con ONLYOFFICE.")
        paginas = paginas_desde_pdf(pdf, todas)
        faltan = [t for _, t, _ in todas if t not in paginas]
        construir(ref, SALIDA, paginas)
        final = Path(tmp) / "final.pdf"
        if a_pdf(SALIDA, final):
            shutil.copy(final, SALIDA_PDF)
    print(f"Generado: {SALIDA}")
    print(f"Generado: {SALIDA_PDF}")
    print(f"Entradas de índice con página: {len(paginas)} de {len(todas)}")
    for t in faltan:
        print("  sin página:", t[:80])


if __name__ == "__main__":
    main()
