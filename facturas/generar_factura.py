#!/usr/bin/env python3
"""
Generador de facturas propias en PDF.

Uso rápido:
    python3 generar_factura.py ejemplo_factura.json --fecha 9/12/2026 --aleatorio

Los datos de TU negocio van en config.json.
Los datos de cada factura (cliente, artículos, notas) van en un archivo JSON aparte.
"""

import argparse
import json
import random
import sys
from datetime import date, datetime, timedelta
from pathlib import Path

from reportlab.lib import colors
from reportlab.lib.enums import TA_RIGHT
from reportlab.lib.pagesizes import LETTER
from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
from reportlab.lib.units import mm
from reportlab.platypus import (
    Image,
    Paragraph,
    SimpleDocTemplate,
    Spacer,
    Table,
    TableStyle,
)

BASE = Path(__file__).resolve().parent
CONTADOR = BASE / "contador.json"


# --------------------------------------------------------------------------- #
# Utilidades
# --------------------------------------------------------------------------- #
def cargar_json(ruta: Path) -> dict:
    try:
        with open(ruta, encoding="utf-8") as f:
            return json.load(f)
    except FileNotFoundError:
        sys.exit(f"No se encontró el archivo: {ruta}")
    except json.JSONDecodeError as e:
        sys.exit(f"JSON inválido en {ruta}: {e}")


def parse_fecha(texto: str) -> date:
    """Acepta dd/mm/aaaa, dd-mm-aaaa o aaaa-mm-dd."""
    for fmt in ("%d/%m/%Y", "%d-%m-%Y", "%Y-%m-%d"):
        try:
            return datetime.strptime(texto, fmt).date()
        except ValueError:
            pass
    raise argparse.ArgumentTypeError(
        f"Fecha inválida '{texto}'. Usa dd/mm/aaaa, por ejemplo 9/12/2026."
    )


def siguiente_consecutivo(inicio: int) -> int:
    datos = {"ultimo": inicio - 1}
    if CONTADOR.exists():
        datos = cargar_json(CONTADOR)
    numero = int(datos.get("ultimo", inicio - 1)) + 1
    with open(CONTADOR, "w", encoding="utf-8") as f:
        json.dump({"ultimo": numero}, f, indent=2)
    return numero


def numero_aleatorio(digitos: int) -> int:
    return random.randint(10 ** (digitos - 1), 10**digitos - 1)


def dinero(valor: float, simbolo: str) -> str:
    return f"{simbolo} {valor:,.2f}"


# --------------------------------------------------------------------------- #
# Construcción del PDF
# --------------------------------------------------------------------------- #
def construir_pdf(cfg: dict, fac: dict, numero: str, fecha: date, salida: Path):
    emisor = cfg["emisor"]
    simbolo = cfg.get("moneda", "$")
    color = colors.HexColor(cfg.get("color", "#1f4e79"))
    fmt_fecha = cfg.get("formato_fecha", "%d/%m/%Y")
    dias_venc = int(fac.get("dias_vencimiento", cfg.get("dias_vencimiento", 15)))
    vencimiento = fecha + timedelta(days=dias_venc)

    estilos = getSampleStyleSheet()
    normal = ParagraphStyle("n", parent=estilos["Normal"], fontSize=9, leading=12)
    peque = ParagraphStyle("p", parent=normal, fontSize=8, textColor=colors.grey)
    titulo = ParagraphStyle(
        "t", parent=normal, fontSize=20, leading=24, textColor=color,
        fontName="Helvetica-Bold", alignment=TA_RIGHT,
    )
    derecha = ParagraphStyle("d", parent=normal, alignment=TA_RIGHT)
    negrita = ParagraphStyle("b", parent=normal, fontName="Helvetica-Bold")

    doc = SimpleDocTemplate(
        str(salida), pagesize=LETTER,
        leftMargin=18 * mm, rightMargin=18 * mm,
        topMargin=16 * mm, bottomMargin=16 * mm,
        title=f"Factura {numero}", author=emisor.get("nombre", ""),
    )
    ancho = doc.width
    h = []

    # --- Encabezado: emisor + datos de la factura ---------------------------
    lineas_emisor = [f"<b><font size=13>{emisor.get('nombre', '')}</font></b>"]
    for clave in ("direccion", "ciudad", "pais"):
        if emisor.get(clave):
            lineas_emisor.append(emisor[clave])
    if emisor.get("ruc"):
        lineas_emisor.append(f"RUC: {emisor['ruc']}")
    contacto = " | ".join(x for x in (emisor.get("telefono"), emisor.get("email")) if x)
    if contacto:
        lineas_emisor.append(contacto)
    if emisor.get("web"):
        lineas_emisor.append(emisor["web"])
    bloque_emisor = [Paragraph("<br/>".join(lineas_emisor), normal)]

    logo = emisor.get("logo")
    if logo and (BASE / logo).exists():
        bloque_emisor.insert(0, Image(str(BASE / logo), width=35 * mm, height=18 * mm,
                                      kind="proportional"))
        bloque_emisor.insert(1, Spacer(1, 3 * mm))

    estado = fac.get("estado", "").upper()
    datos_fac = [
        Paragraph(cfg.get("titulo", "FACTURA"), titulo),
        Spacer(1, 2 * mm),
        Paragraph(f"<b>No. de factura:</b> {numero}", derecha),
        Paragraph(f"<b>Fecha:</b> {fecha.strftime(fmt_fecha)}", derecha),
        Paragraph(f"<b>Vencimiento:</b> {vencimiento.strftime(fmt_fecha)}", derecha),
    ]
    if estado:
        col = "#2e7d32" if estado == "PAGADA" else "#c62828"
        datos_fac.append(Paragraph(f"<b><font color='{col}'>{estado}</font></b>", derecha))

    enc = Table([[bloque_emisor, datos_fac]], colWidths=[ancho * 0.58, ancho * 0.42])
    enc.setStyle(TableStyle([("VALIGN", (0, 0), (-1, -1), "TOP"),
                             ("LEFTPADDING", (0, 0), (-1, -1), 0),
                             ("RIGHTPADDING", (0, 0), (-1, -1), 0)]))
    h += [enc, Spacer(1, 6 * mm)]

    # --- Cliente ------------------------------------------------------------
    cli = fac.get("cliente", {})
    lineas_cli = [f"<b>{cli.get('nombre', '')}</b>"]
    for clave in ("direccion", "ciudad", "pais"):
        if cli.get(clave):
            lineas_cli.append(cli[clave])
    if cli.get("ruc"):
        lineas_cli.append(f"RUC/Cédula: {cli['ruc']}")
    contacto_cli = " | ".join(x for x in (cli.get("telefono"), cli.get("email")) if x)
    if contacto_cli:
        lineas_cli.append(contacto_cli)

    tabla_cli = Table(
        [[Paragraph("<font color='white'><b>FACTURAR A</b></font>", normal)],
         [Paragraph("<br/>".join(lineas_cli), normal)]],
        colWidths=[ancho * 0.55], hAlign="LEFT",
    )
    tabla_cli.setStyle(TableStyle([
        ("BACKGROUND", (0, 0), (-1, 0), color),
        ("BOX", (0, 0), (-1, -1), 0.5, color),
        ("TOPPADDING", (0, 0), (-1, -1), 4),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 4),
    ]))
    h += [tabla_cli, Spacer(1, 6 * mm)]

    # --- Artículos ----------------------------------------------------------
    filas = [["Cant.", "Código", "Descripción", "Precio unit.", "Importe"]]
    subtotal = 0.0
    for it in fac.get("items", []):
        cant = float(it.get("cantidad", 1))
        precio = float(it.get("precio", 0))
        importe = cant * precio
        subtotal += importe
        filas.append([
            f"{cant:g}",
            it.get("codigo", ""),
            Paragraph(it.get("descripcion", ""), normal),
            dinero(precio, simbolo),
            dinero(importe, simbolo),
        ])

    descuento = float(fac.get("descuento", 0))
    tasa_iva = float(fac.get("iva", cfg.get("iva", 0)))
    base_imp = subtotal - descuento
    iva = base_imp * tasa_iva / 100
    total = base_imp + iva
    pagado = float(fac.get("pagado", total if estado == "PAGADA" else 0))
    saldo = total - pagado

    tabla_items = Table(
        filas, repeatRows=1,
        colWidths=[ancho * 0.08, ancho * 0.13, ancho * 0.45, ancho * 0.17, ancho * 0.17],
    )
    tabla_items.setStyle(TableStyle([
        ("BACKGROUND", (0, 0), (-1, 0), color),
        ("TEXTCOLOR", (0, 0), (-1, 0), colors.white),
        ("FONTNAME", (0, 0), (-1, 0), "Helvetica-Bold"),
        ("FONTSIZE", (0, 0), (-1, -1), 9),
        ("ALIGN", (0, 0), (0, -1), "CENTER"),
        ("ALIGN", (3, 0), (-1, -1), "RIGHT"),
        ("VALIGN", (0, 0), (-1, -1), "MIDDLE"),
        ("ROWBACKGROUNDS", (0, 1), (-1, -1), [colors.white, colors.HexColor("#f3f6fa")]),
        ("LINEBELOW", (0, -1), (-1, -1), 0.5, color),
        ("TOPPADDING", (0, 0), (-1, -1), 5),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 5),
    ]))
    h += [tabla_items, Spacer(1, 4 * mm)]

    # --- Totales ------------------------------------------------------------
    tot = [["Subtotal", dinero(subtotal, simbolo)]]
    if descuento:
        tot.append(["Descuento", f"- {dinero(descuento, simbolo)}"])
    if tasa_iva:
        tot.append([f"IVA ({tasa_iva:g}%)", dinero(iva, simbolo)])
    tot.append(["Total", dinero(total, simbolo)])
    if pagado:
        tot.append(["Pagado", dinero(pagado, simbolo)])
        tot.append(["Saldo pendiente", dinero(saldo, simbolo)])
    idx_total = next(i for i, r in enumerate(tot) if r[0] == "Total")

    tabla_tot = Table(tot, colWidths=[ancho * 0.2, ancho * 0.17], hAlign="RIGHT")
    tabla_tot.setStyle(TableStyle([
        ("ALIGN", (0, 0), (-1, -1), "RIGHT"),
        ("FONTSIZE", (0, 0), (-1, -1), 9),
        ("FONTNAME", (0, idx_total), (-1, idx_total), "Helvetica-Bold"),
        ("LINEABOVE", (0, idx_total), (-1, idx_total), 0.8, color),
        ("TEXTCOLOR", (0, idx_total), (-1, idx_total), color),
    ]))
    h += [tabla_tot, Spacer(1, 8 * mm)]

    # --- Notas y forma de pago ---------------------------------------------
    if fac.get("notas"):
        h += [Paragraph("Notas", negrita), Paragraph(fac["notas"], normal), Spacer(1, 4 * mm)]
    pago = fac.get("forma_pago") or cfg.get("forma_pago")
    if pago:
        h += [Paragraph("Forma de pago", negrita), Paragraph(pago, normal), Spacer(1, 4 * mm)]

    # --- Pie de página ------------------------------------------------------
    pie = cfg.get("pie", "")

    def dibujar_pie(canvas, _doc):
        canvas.saveState()
        canvas.setFont("Helvetica", 7.5)
        canvas.setFillColor(colors.grey)
        if pie:
            canvas.drawCentredString(LETTER[0] / 2, 10 * mm, pie)
        canvas.drawRightString(LETTER[0] - 18 * mm, 10 * mm, f"Página {_doc.page}")
        canvas.restoreState()

    doc.build(h, onFirstPage=dibujar_pie, onLaterPages=dibujar_pie)
    return total


# --------------------------------------------------------------------------- #
# CLI
# --------------------------------------------------------------------------- #
def main():
    ap = argparse.ArgumentParser(description="Genera una factura PDF con tus propios datos.")
    ap.add_argument("datos", type=Path, help="JSON con cliente e items de la factura")
    ap.add_argument("--config", type=Path, default=BASE / "config.json",
                    help="JSON con los datos de tu negocio (por defecto config.json)")
    ap.add_argument("--fecha", type=parse_fecha, default=None,
                    help="Fecha de emisión dd/mm/aaaa (por defecto: hoy)")
    grupo = ap.add_mutually_exclusive_group()
    grupo.add_argument("--numero", help="Número de factura fijo")
    grupo.add_argument("--aleatorio", action="store_true",
                       help="Usar un número de factura aleatorio")
    ap.add_argument("--salida", type=Path, default=None, help="Ruta del PDF a generar")
    args = ap.parse_args()

    cfg = cargar_json(args.config)
    fac = cargar_json(args.datos)

    fecha = args.fecha or (parse_fecha(fac["fecha"]) if fac.get("fecha") else date.today())

    prefijo = cfg.get("prefijo", "")
    if args.numero:
        numero = args.numero
    elif args.aleatorio:
        numero = f"{prefijo}{numero_aleatorio(int(cfg.get('digitos_aleatorio', 7)))}"
    else:
        numero = f"{prefijo}{siguiente_consecutivo(int(cfg.get('inicio_consecutivo', 1))):0{int(cfg.get('relleno', 6))}d}"

    salida = args.salida or BASE / "salida" / f"Factura_{numero}.pdf"
    salida.parent.mkdir(parents=True, exist_ok=True)

    total = construir_pdf(cfg, fac, numero, fecha, salida)
    print(f"Factura {numero} | fecha {fecha.strftime('%d/%m/%Y')} | total {total:,.2f}")
    print(f"PDF: {salida}")


if __name__ == "__main__":
    main()
