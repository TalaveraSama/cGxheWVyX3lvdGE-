# Generador de facturas propias

Crea facturas en PDF con los datos de **tu negocio**: número consecutivo o aleatorio, la fecha que tú elijas, IVA, descuento y estado (Pendiente / Pagada).

## Instalación

```bash
pip install -r facturas/requirements.txt
```

## Configuración

1. **`facturas/config.json`**: datos de tu negocio (nombre, RUC, dirección, teléfono, logo, moneda, IVA, color, prefijo y forma de pago). Se edita una sola vez.
2. **Un JSON por factura** (copia `facturas/ejemplo_factura.json`): cliente, artículos, descuento, estado y notas.

## Uso

```bash
cd facturas

# Número consecutivo (F-000001, F-000002, ...) con fecha de hoy
python3 generar_factura.py ejemplo_factura.json

# Fecha específica (dd/mm/aaaa)
python3 generar_factura.py ejemplo_factura.json --fecha 9/12/2026

# Número aleatorio
python3 generar_factura.py ejemplo_factura.json --fecha 9/12/2026 --aleatorio

# Número fijo y ruta de salida
python3 generar_factura.py ejemplo_factura.json --numero F-000123 --salida mi_factura.pdf
```

Los PDF se guardan en `facturas/salida/` y el último consecutivo usado se guarda en `facturas/contador.json`. Git ignora los dos.

Ver `facturas/ejemplo_salida.pdf` como muestra.

### Opciones de `config.json`

| Clave | Descripción |
|---|---|
| `moneda` | Símbolo de moneda (`$`, `C$`, ...) |
| `iva` | Porcentaje de IVA (0 para no aplicar) |
| `dias_vencimiento` | Días entre la emisión y el vencimiento |
| `prefijo` | Prefijo del número (`F-`) |
| `inicio_consecutivo` / `relleno` | Primer número y cantidad de dígitos del consecutivo |
| `digitos_aleatorio` | Dígitos del número aleatorio |
| `emisor.logo` | Ruta a un PNG/JPG relativa a `facturas/` |
| `color` | Color principal en hexadecimal |
