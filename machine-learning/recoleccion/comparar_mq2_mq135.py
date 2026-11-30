import csv, sys, statistics
from pathlib import Path

for ruta in map(Path, sys.argv[1:]):
    with open(ruta, newline="", encoding="utf-8") as f:
        filas = list(csv.DictReader(f))
    def sube(c):
        v = [int(r[c]) for r in filas]
        base = statistics.median(v[:7])
        return (max(v) - base) / base * 100 if base else 0
    print(f"{ruta.name:28} MQ6 +{sube('mq6'):.0f}%   col mq2 +{sube('mq2'):.0f}%   col mq135 +{sube('mq135'):.0f}%")