import csv, sys
from pathlib import Path

destino = Path("machine-learning/datos_corregidos")
destino.mkdir(exist_ok=True)

for ruta in map(Path, sys.argv[1:]):
    with open(ruta, newline="", encoding="utf-8") as f:
        lector = csv.DictReader(f)
        campos = lector.fieldnames
        filas = list(lector)
    for fila in filas:
        fila["mq2"], fila["mq135"] = fila["mq135"], fila["mq2"]
    salida = destino / ruta.name
    with open(salida, "w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=campos)
        w.writeheader()
        w.writerows(filas)
    print("listo:", salida)