    const int PIN_FLAMA = 33;

    void setup() {
      Serial.begin(115200);
      analogReadResolution(12);
    }

    void loop() {
      int minimo = 4095, maximo = 0, anterior = -1, dirAnterior = 0, cambios = 0;
      long suma = 0;
      for (int i = 0; i < 20; i++) {
        int v = analogRead(PIN_FLAMA);
        suma += v;
        if (v < minimo) minimo = v;
        if (v > maximo) maximo = v;
        if (anterior >= 0) {
          int d = v - anterior;
          int dir = d > 20 ? 1 : (d < -20 ? -1 : 0);
          if (dir != 0) {
            if (dirAnterior != 0 && dir != dirAnterior) cambios++;
            dirAnterior = dir;
          }
        }
        anterior = v;
        delay(50);
      }
      Serial.printf("min=%d max=%d prom=%ld cambios=%d\n", minimo, maximo, suma / 20, cambios);
    }
