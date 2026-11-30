"""Entrena el modelo de HUMO (arbol pequeno que usa solo el MQ-2) y lo exporta a C++.

Usa: seguro_0*.csv (aire limpio) + humo_precaucion_0*.csv + humo_peligro_0*.csv
desde datos_recortados/. El modelo de GAS (modelo_riesgo_esp32.h) NO se toca.
En el ESP32 el estado final es el mas alto de los dos modelos (gas, humo).

Salida (en resultados/): modelo_humo_esp32.h, modelo_humo.joblib, metricas_humo.json
"""
from __future__ import annotations
import json
from pathlib import Path

import joblib
import numpy as np
from sklearn.tree import DecisionTreeClassifier

from exportar_a_esp32 import generar_cabecera
from funciones_ml import CLASES, FEATURES, construir_features, leer_dataset
from rutas import BASE_DIR, RESULTADOS

RECORTADOS = BASE_DIR / "datos_recortados"


def nuevo_arbol():
    return DecisionTreeClassifier(max_depth=3, min_samples_leaf=6,
                                  class_weight="balanced", random_state=42)


def main():
    rutas = sorted(list(RECORTADOS.glob("seguro_0*.csv")) + list(RECORTADOS.glob("humo_*.csv")))
    if len(rutas) != 9:
        raise SystemExit(f"Esperaba 9 sesiones (3 seguro + 6 humo) en {RECORTADOS} y encontre {len(rutas)}. "
                         "Ejecuta antes recortar_sesiones.py")
    X, y, grupos = construir_features(leer_dataset(rutas))
    # Solo el MQ-2 decide: se ponen en 0 llama, MQ-6 y MQ-135 (y sus deltas y medias).
    quitar = [i for i, f in enumerate(FEATURES) if any(k in f for k in ("llama", "mq6", "mq135"))]
    X = X.copy()
    X[:, quitar] = 0

    # Honesto: se deja una sesion fuera, se entrena con el resto y se prueba en esa.
    por_sesion = {}
    for s in sorted(set(grupos)):
        te = grupos == s
        pred = nuevo_arbol().fit(X[~te], y[~te]).predict(X[te])
        por_sesion[s] = {"clase": CLASES[int(y[te][0])], "filas": int(te.sum()),
                         "acierto": round(float((pred == y[te]).mean()), 3)}
    print("Acierto dejando cada sesion fuera:")
    for s, r in por_sesion.items():
        print(f"  {s:20} {r['clase']:10} {r['acierto']:.0%}  ({r['filas']} filas)")

    modelo = nuevo_arbol().fit(X, y)
    cab = generar_cabecera(modelo)
    cab = (cab.replace("MODELO_RIESGO_ESP32_H", "MODELO_HUMO_ESP32_H")
              .replace("evaluar_arbol_", "evaluar_arbol_humo_")
              .replace("clasificarRiesgoML", "clasificarHumoML"))
    RESULTADOS.mkdir(parents=True, exist_ok=True)
    (RESULTADOS / "modelo_humo_esp32.h").write_text(cab, encoding="utf-8")
    joblib.dump({"modelo": modelo, "features": FEATURES, "clases": CLASES}, RESULTADOS / "modelo_humo.joblib")
    (RESULTADOS / "metricas_humo.json").write_text(
        json.dumps({"sesiones": [p.name for p in rutas], "una_sesion_fuera": por_sesion},
                   ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"\nListo: {RESULTADOS / 'modelo_humo_esp32.h'}")


if __name__ == "__main__":
    main()
