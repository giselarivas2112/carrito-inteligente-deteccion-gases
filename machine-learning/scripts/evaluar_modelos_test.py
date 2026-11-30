"""Evalua arbol, Random Forest y k-NN (ya entrenados por entrenar_3_clases.py)
sobre las MISMAS sesiones de prueba que uso el entrenador.

Sirve para saber cuanto acierta el modelo que SI se puede exportar a la ESP32
(arbol o Random Forest), porque entrenar_3_clases.py solo informa el del ganador
(si gano k-NN, no se puede exportar).

Uso, desde la raiz del repo:
    python .\\machine-learning\\evaluar_modelos_test.py

Necesita que ya exista machine-learning\\resultados\\ con metricas_3clases.json y
modelos_comparados.joblib (los crea entrenar_3_clases.py).
"""
from __future__ import annotations

import json
import sys

import joblib
import numpy as np
from sklearn.metrics import accuracy_score, confusion_matrix, f1_score, recall_score

from funciones_ml import CLASES, FEATURES, construir_features, leer_dataset
from rutas import DATOS, RESULTADOS


def main() -> None:
    metricas = RESULTADOS / "metricas_3clases.json"
    modelos = RESULTADOS / "modelos_comparados.joblib"
    if not metricas.is_file() or not modelos.is_file():
        sys.exit("Falta entrenar primero: python .\\machine-learning\\entrenar_3_clases.py --datos ...")

    reporte = json.loads(metricas.read_text(encoding="utf-8"))
    sesiones_prueba = reporte["particion_sesiones"]["prueba"]

    # Mismos archivos que usa el entrenamiento: las 9 sesiones propias.
    rutas = sorted(
        p for patron in ("seguro_0*.csv", "precaucion_0*.csv", "peligro_0*.csv") for p in DATOS.glob(patron)
    )
    if not rutas:
        sys.exit(f"No encontre CSV de sesiones en {DATOS}")

    filas = leer_dataset(rutas)
    X, y, grupos = construir_features(filas)
    mascara = np.isin(grupos, sesiones_prueba)
    if not mascara.any():
        sys.exit("Las sesiones de prueba del reporte no coinciden con los CSV actuales; vuelve a entrenar.")

    pack = joblib.load(modelos)
    if pack.get("features") != FEATURES:
        sys.exit("El orden de variables de los modelos no coincide con funciones_ml.FEATURES.")

    Xte, yte = X[mascara], y[mascara]
    print(f"Sesiones de prueba: {', '.join(sorted(sesiones_prueba))}  ({len(yte)} filas)\n")

    for nombre in ("arbol", "random_forest", "knn"):
        modelo = pack["modelos"][nombre]
        pred = modelo.predict(Xte)
        matriz = confusion_matrix(yte, pred, labels=[0, 1, 2])
        exportable = "SI se puede exportar" if nombre != "knn" else "NO se puede exportar"
        print(f"=== {nombre}  ({exportable})")
        print(f"acierto {accuracy_score(yte, pred):.3f} | F1 macro {f1_score(yte, pred, average='macro', zero_division=0):.3f}"
              f" | recall peligro {recall_score(yte, pred, labels=[2], average='macro', zero_division=0):.3f}")
        print("matriz (filas = real, columnas = predicho):")
        print("                 " + "  ".join(f"{c:>10}" for c in CLASES))
        for i, fila in enumerate(matriz):
            print(f"{CLASES[i]:>15}  " + "  ".join(f"{int(v):>10}" for v in fila))
        print()


if __name__ == "__main__":
    main()
