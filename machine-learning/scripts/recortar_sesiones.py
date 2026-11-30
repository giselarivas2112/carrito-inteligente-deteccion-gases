"""Recorta las sesiones de gas y de humo y las deja en datos_recortados/.

- seguro: se queda la sesion completa (aire limpio).
- gas (precaucion_0*, peligro_0*): se guia por el MQ-6, igual que antes.
- humo (humo_precaucion_0*, humo_peligro_0*): se guia por el MQ-2, que es el que reacciona al humo.

En las dos se conservan las filas desde la primera hasta la ultima donde el sensor guia
supera  base + FRACCION * (pico - base).  La base es el promedio de las 3 primeras filas.
"""
import csv
import sys
from pathlib import Path

BASE = Path(__file__).resolve().parent
ORIGEN = BASE / "datos"
DESTINO = BASE / "datos_recortados"
DESTINO.mkdir(exist_ok=True)

FRACCION_GAS = 0.5
FRACCION_HUMO = float(sys.argv[1]) if len(sys.argv) > 1 else 0.3

SESIONES = []
for clase in ("seguro", "precaucion", "peligro"):
    for i in (1, 2, 3):
        SESIONES.append((f"{clase}_{i:02d}.csv", clase, "mq6", FRACCION_GAS))
for clase in ("precaucion", "peligro"):
    for i in (1, 2, 3):
        SESIONES.append((f"humo_{clase}_{i:02d}.csv", clase, "mq2", FRACCION_HUMO))

for nombre, clase, sensor, fraccion in SESIONES:
    with open(ORIGEN / nombre, newline="", encoding="utf-8-sig") as f:
        lector = csv.DictReader(f)
        campos = lector.fieldnames
        filas = list(lector)
    total = len(filas)
    if clase != "seguro":
        v = [int(r[sensor]) for r in filas]
        base = sum(v[:3]) / 3
        umbral = base + fraccion * (max(v) - base)
        idx = [k for k, x in enumerate(v) if x >= umbral]
        filas = filas[idx[0]: idx[-1] + 1]
    with open(DESTINO / nombre, "w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=campos)
        w.writeheader()
        w.writerows(filas)
    print(f"{nombre}: {len(filas)} de {total} filas")
