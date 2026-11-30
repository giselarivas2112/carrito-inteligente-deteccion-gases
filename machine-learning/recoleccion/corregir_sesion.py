import csv, sys
from pathlib import Path

for a in sys.argv[1:]:
    p = Path(a)
    with open(p, newline="", encoding="utf-8-sig") as f:
        lector = csv.DictReader(f)
        campos = list(lector.fieldnames)
        filas = list(lector)
    if "sesion" not in campos or not filas:
        print("saltado (sin columna sesion o sin filas):", p.name)
        continue
    for fila in filas:
        fila["sesion"] = p.stem
    with open(p, "w", newline="", encoding="utf-8-sig") as f:
        w = csv.DictWriter(f, fieldnames=campos)
        w.writeheader()
        w.writerows(filas)
    print("corregido:", p.name, "->", p.stem)
