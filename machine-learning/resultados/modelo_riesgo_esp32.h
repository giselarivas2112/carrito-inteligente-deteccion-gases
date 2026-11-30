// GENERADO AUTOMATICAMENTE. SOLO PROTOTIPO ACADEMICO; NO DETECTOR CERTIFICADO.
// Entradas (en este orden): MQ2, MQ6, MQ135, LLAMA; delta de cada uno; media movil de 5 de cada uno.
// Resultado: 0=seguro, 1=precaucion, 2=peligro (CLASIFICACION EXPERIMENTAL).
#ifndef MODELO_RIESGO_ESP32_H
#define MODELO_RIESGO_ESP32_H

static inline void evaluar_arbol_000(const float x[12], float p[3]) {
    if (x[9] <= 571.75) {
        if (x[5] <= -2.5) {
            p[0] += 1.0f;
            p[1] += 0.0f;
            p[2] += 0.0f;
        } else {
            p[0] += 1.0f;
            p[1] += 0.0f;
            p[2] += 0.0f;
        }
    } else {
        if (x[9] <= 1635.0999755859375) {
            p[0] += 0.0f;
            p[1] += 1.0f;
            p[2] += 0.0f;
        } else {
            if (x[2] <= 490) {
                p[0] += 0.0f;
                p[1] += 0.0f;
                p[2] += 1.0f;
            } else {
                p[0] += 0.0f;
                p[1] += 0.0f;
                p[2] += 1.0f;
            }
        }
    }
}

static inline int clasificarRiesgoML(const float x[12]) {
    float p[3] = {0.0f, 0.0f, 0.0f};
    evaluar_arbol_000(x, p);
    int clase = 0;
    if (p[1] > p[clase]) clase = 1;
    if (p[2] > p[clase]) clase = 2;
    return clase;
}

#endif // MODELO_RIESGO_ESP32_H
