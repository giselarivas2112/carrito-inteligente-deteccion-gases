const int PIN_IN1 = 13, PIN_IN2 = 25;     
const int PIN_IN3 = 27, PIN_IN4 = 26;     
const int PIN_ENA = 23, PIN_ENB = 18;    
const bool INVERTIR_IZQ = true;
const bool INVERTIR_DER = true;

const int PIN_TRIG    = 17;
const int PIN_ECHO    = 16;
const int PIN_ENC_IZQ = 21;
const int PIN_ENC_DER = 19;
const int PIN_SERVO   = 22;

const int PWM_FREQ = 1000, PWM_RES = 8;
const int CANAL_A = 0, CANAL_B = 1, CANAL_SERVO = 4;   
const int VELOCIDAD_MIN = 35;                         

const int SERVO_FRENTE = 90, SERVO_IZQ = 180, SERVO_DER = 0;

const int   PULSOS_POR_VUELTA = 20;
const float ANCHO_EJE_CM      = 13.0;
const float TRIM_IZQ = 1.0, TRIM_DER = 1.0;
const float KP_RECTO = 2.0, MAX_AJUSTE = 15.0;

float DIAMETRO_LLANTA_CM = 6.5;   
float FACTOR_GIRO        = 1.0;   
float DIST_PARED_CM      = 20.0;  
int   velAvance          = 50;    
int   velGiro            = 50;    


const float SEPARACION_MAX_CM = 50.0;   
const float MARGEN_CM         = 20.0;   

float cmPorPulso() { return (PI * DIAMETRO_LLANTA_CM) / PULSOS_POR_VUELTA; }

// ---------------- Encoders ----------------
volatile unsigned long pulsosIzq = 0, pulsosDer = 0;
void IRAM_ATTR isrIzq() { pulsosIzq++; }
void IRAM_ATTR isrDer() { pulsosDer++; }

void resetPulsos() { noInterrupts(); pulsosIzq = 0; pulsosDer = 0; interrupts(); }
void leerPulsos(long &i, long &d) { noInterrupts(); i = pulsosIzq; d = pulsosDer; interrupts(); }

// ---------------- PWM ----------------
void pwmIniciar() {
#if defined(ESP_ARDUINO_VERSION_MAJOR) && ESP_ARDUINO_VERSION_MAJOR >= 3
  ledcAttach(PIN_ENA, PWM_FREQ, PWM_RES);
  ledcAttach(PIN_ENB, PWM_FREQ, PWM_RES);
#else
  ledcSetup(CANAL_A, PWM_FREQ, PWM_RES);
  ledcSetup(CANAL_B, PWM_FREQ, PWM_RES);
  ledcAttachPin(PIN_ENA, CANAL_A);
  ledcAttachPin(PIN_ENB, CANAL_B);
#endif
}

void pwmLado(int lado, int duty) {      // 0 = izquierdo, 1 = derecho
#if defined(ESP_ARDUINO_VERSION_MAJOR) && ESP_ARDUINO_VERSION_MAJOR >= 3
  ledcWrite(lado == 0 ? PIN_ENA : PIN_ENB, duty);
#else
  ledcWrite(lado == 0 ? CANAL_A : CANAL_B, duty);
#endif
}


void setLado(int a, int b, int lado, float pct, float trim, bool invertir) {
  if (pct == 0) {
    digitalWrite(a, LOW); digitalWrite(b, LOW);
    pwmLado(lado, 0);
    return;
  }
  bool adelante = pct > 0;
  if (invertir) adelante = !adelante;
  digitalWrite(a, adelante ? HIGH : LOW);
  digitalWrite(b, adelante ? LOW : HIGH);
  int v = constrain((int)(fabs(pct) * trim + 0.5), VELOCIDAD_MIN, 100);
  pwmLado(lado, map(v, 0, 100, 0, 255));
}

void motorPct(float izq, float der) {
  setLado(PIN_IN1, PIN_IN2, 0, izq, TRIM_IZQ, INVERTIR_IZQ);
  setLado(PIN_IN3, PIN_IN4, 1, der, TRIM_DER, INVERTIR_DER);
}
void parar() { motorPct(0, 0); }

void servoAngulo(int angulo) {
  int a = constrain(angulo, 0, 180);
  int us = map(a, 0, 180, 500, 2400);
  uint32_t duty = (uint32_t)us * 65535UL / 20000UL;
#if defined(ESP_ARDUINO_VERSION_MAJOR) && ESP_ARDUINO_VERSION_MAJOR >= 3
  ledcWrite(PIN_SERVO, duty);
#else
  ledcWrite(CANAL_SERVO, duty);
#endif
}

void servoIniciar() {
#if defined(ESP_ARDUINO_VERSION_MAJOR) && ESP_ARDUINO_VERSION_MAJOR >= 3
  ledcAttach(PIN_SERVO, 50, 16);
#else
  ledcSetup(CANAL_SERVO, 50, 16);
  ledcAttachPin(PIN_SERVO, CANAL_SERVO);
#endif
  servoAngulo(SERVO_FRENTE);
}

// ---------------- Ultrasónico ----------------
float leerDistanciaCm() {
  digitalWrite(PIN_TRIG, LOW);  delayMicroseconds(2);
  digitalWrite(PIN_TRIG, HIGH); delayMicroseconds(10);
  digitalWrite(PIN_TRIG, LOW);
  unsigned long d = pulseIn(PIN_ECHO, HIGH, 25000);
  if (d == 0) return 999;
  return d * 0.0343 / 2.0;
}

float distanciaMediana() {
  float v[5];
  for (int i = 0; i < 5; i++) { v[i] = leerDistanciaCm(); delay(30); }
  for (int i = 1; i < 5; i++) {
    float k = v[i]; int j = i - 1;
    while (j >= 0 && v[j] > k) { v[j + 1] = v[j]; j--; }
    v[j + 1] = k;
  }
  return v[2];
}

float medirEn(int angulo) {
  servoAngulo(angulo);
  delay(600);                         
  return distanciaMediana();
}


int elegirLado(float &izq, float &der) {
  izq = medirEn(SERVO_IZQ);
  der = medirEn(SERVO_DER);
  servoAngulo(SERVO_FRENTE);
  delay(400);
  return (izq > der) ? +1 : -1;
}

// ---------------- Movimiento ----------------
float ultimoPromPulsos = 0;

bool cancelar() {                   
  if (Serial.available()) {
    while (Serial.available()) Serial.read();
    parar();
    Serial.println("** CANCELADO **");
    return true;
  }
  return false;
}


void avanzarRecto(float cmMax, bool usarPared) {
  resetPulsos();
  float objetivo = cmMax > 0 ? cmMax / cmPorPulso() : 0;
  int contPared = 0;
  unsigned long ultimaMedida = 0, t0 = millis();
  long i = 0, d = 0;
  while (true) {
    leerPulsos(i, d);
    if (objetivo > 0 && (i + d) / 2.0 >= objetivo) break;
    if (usarPared && millis() - ultimaMedida >= 50) {
      ultimaMedida = millis();
      contPared = (leerDistanciaCm() < DIST_PARED_CM) ? contPared + 1 : 0;
      if (contPared >= 2) break;
    }
    if (millis() - t0 > 90000) { Serial.println("Timeout"); break; }
    if (cancelar()) return;
    float c = constrain(KP_RECTO * (float)(i - d), -MAX_AJUSTE, MAX_AJUSTE);
    motorPct(velAvance - c, velAvance + c);
    delay(10);
  }
  parar();
  delay(300);
  leerPulsos(i, d);
  ultimoPromPulsos = (i + d) / 2.0;
  Serial.printf("Pulsos izq=%ld der=%ld (prom %.1f) = %.1f cm teóricos\n",
                i, d, ultimoPromPulsos, ultimoPromPulsos * cmPorPulso());
}


void girar90(int lado) {
  resetPulsos();
  float objetivo = ((PI * ANCHO_EJE_CM / 4.0) * FACTOR_GIRO) / cmPorPulso();
  unsigned long t0 = millis();
  motorPct(-lado * velGiro, lado * velGiro);
  long i = 0, d = 0;
  while (true) {
    leerPulsos(i, d);
    if ((i + d) / 2.0 >= objetivo) break;
    if (millis() - t0 > 4000) { Serial.println("Timeout: sube la velocidad de giro (v)"); break; }
    if (cancelar()) return;
    delay(2);
  }
  parar();
  unsigned long dt = millis() - t0;
  delay(400);
  leerPulsos(i, d);                  
  Serial.printf("Giro %s: objetivo %.1f pulsos, %lu ms, final izq=%ld der=%ld\n",
                lado > 0 ? "IZQ" : "DER", objetivo, dt, i, d);
}


int filas = 2;
float pasoFilaCm = 40;

bool planificar(float anchoCm) {
  float util = anchoCm - 2 * MARGEN_CM;
  if (util < 20) return false;
  filas = (int)ceil(util / SEPARACION_MAX_CM) + 1;
  if (filas < 2) filas = 2;
  pasoFilaCm = util / (filas - 1);
  return true;
}

void zigzag(float largoM, float anchoM) {
  float largo = largoM * 100.0, ancho = anchoM * 100.0;
  if (!planificar(ancho)) { Serial.println("Ancho muy chico para el carro."); return; }
  Serial.printf("Filas: %d, separación entre filas: %.1f cm\n", filas, pasoFilaCm);

  servoAngulo(SERVO_FRENTE);
  delay(500);
  float izq, der;
  int lado = elegirLado(izq, der);
  Serial.printf("Espacio izq=%.0f cm, der=%.0f cm -> primera vuelta a la %s\n",
                izq, der, lado > 0 ? "IZQUIERDA" : "DERECHA");

  for (int fila = 1; fila <= filas; fila++) {
    Serial.printf("--- Fila %d de %d ---\n", fila, filas);
    avanzarRecto(largo + 40.0, true);   
    if (fila == filas) break;
    girar90(lado);
    avanzarRecto(pasoFilaCm, false);
    girar90(lado);
    lado = -lado;                        
  }
  parar();
  Serial.println("Recorrido terminado.");
}

// ---------------- Comandos ----------------
void ayuda() {
  Serial.println(F("\n=== COMANDOS (escribe y Enter) ==="));
  Serial.println(F("h          ayuda"));
  Serial.println(F("p          valores actuales (listos para pegar en el principal)"));
  Serial.println(F("e          monitor de encoders 10 s (gira las llantas a mano)"));
  Serial.println(F("m          prueba de motores: izquierdo y luego derecho"));
  Serial.println(F("a [cm]     avanza derecho (def. 100 cm) y muestra pulsos"));
  Serial.println(F("k cm       distancia REAL de 'a' en cm -> corrige DIAMETRO_LLANTA_CM"));
  Serial.println(F("i / d      giro de 90 a la izquierda / derecha"));
  Serial.println(F("f x        fija FACTOR_GIRO (ej. f 1.1)"));
  Serial.println(F("4          4 giros izquierda seguidos (deben dar 360)"));
  Serial.println(F("u [cm]     vuelta en U de prueba: giro, avanza (def. 40 cm), giro"));
  Serial.println(F("w [cm]     avanza hasta la pared y para a esa distancia"));
  Serial.println(F("s          servo mira izq/der/frente y muestra distancias"));
  Serial.println(F("v av giro  velocidades en % (ej. v 50 55)"));
  Serial.println(F("z L A      zigzag completo (largo y ancho en METROS, ej. z 2 2)"));
  Serial.println(F("cualquier tecla durante un movimiento = parar\n"));
}

void parametros() {
  Serial.println(F("--- pega esto en el principal ---"));
  Serial.printf("const float DIAMETRO_LLANTA_CM = %.3f;\n", DIAMETRO_LLANTA_CM);
  Serial.printf("const float FACTOR_GIRO        = %.2f;\n", FACTOR_GIRO);
  Serial.printf("const float DIST_PARED_CM      = %.1f;\n", DIST_PARED_CM);
  Serial.printf("(velocidad avance %d %%, giro %d %%)\n", velAvance, velGiro);
}

void procesar(String linea) {
  linea.trim();
  if (linea.length() == 0) return;
  char c = linea.charAt(0);
  float a = 0, b = 0;
  sscanf(linea.c_str() + 1, "%f %f", &a, &b);

  switch (c) {
    case 'h': ayuda(); break;
    case 'p': parametros(); break;

    case 'e': {
      unsigned long t0 = millis();
      while (millis() - t0 < 10000 && !cancelar()) {
        long i, d; leerPulsos(i, d);
        Serial.printf("izq=%ld der=%ld\n", i, d);
        delay(200);
      }
    } break;

    case 'm': {
      long i, d;
      resetPulsos();
      Serial.println("Lado IZQUIERDO adelante 1 s...");
      motorPct(velAvance, 0); delay(1000); parar(); delay(500);
      leerPulsos(i, d);
      Serial.printf("pulsos izq=%ld der=%ld (solo izq debe contar)\n", i, d);
      resetPulsos();
      Serial.println("Lado DERECHO adelante 1 s...");
      motorPct(0, velAvance); delay(1000); parar(); delay(500);
      leerPulsos(i, d);
      Serial.printf("pulsos izq=%ld der=%ld (solo der debe contar)\n", i, d);
    } break;

    case 'a': avanzarRecto(a > 0 ? a : 100.0, false); break;

    case 'k':
      if (a > 0 && ultimoPromPulsos > 0) {
        float cmPulso = a / ultimoPromPulsos;
        DIAMETRO_LLANTA_CM = cmPulso * PULSOS_POR_VUELTA / PI;
        Serial.printf("DIAMETRO_LLANTA_CM = %.3f  (%.3f cm por pulso)\n", DIAMETRO_LLANTA_CM, cmPulso);
      } else Serial.println("Primero corre 'a' y luego 'k <cm reales>'");
      break;

    case 'i': girar90(+1); break;
    case 'd': girar90(-1); break;
    case 'f': if (a > 0) { FACTOR_GIRO = a; Serial.printf("FACTOR_GIRO = %.2f\n", FACTOR_GIRO); } break;

    case '4':
      for (int n = 0; n < 4; n++) { girar90(+1); if (Serial.available()) break; delay(500); }
      Serial.println("¿Quedó mirando igual que al inicio?");
      break;

    case 'u': {
      float paso = a > 0 ? a : 40.0;
      girar90(+1); avanzarRecto(paso, false); girar90(+1);
    } break;

    case 'w':
      if (a > 0) DIST_PARED_CM = a;
      servoAngulo(SERVO_FRENTE); delay(500);
      avanzarRecto(0, true);
      Serial.printf("Distancia final a la pared: %.1f cm (meta %.0f)\n", distanciaMediana(), DIST_PARED_CM);
      break;

    case 's': {
      float izq = medirEn(SERVO_IZQ);
      float der = medirEn(SERVO_DER);
      float fte = medirEn(SERVO_FRENTE);
      Serial.printf("izq(%d°)=%.0f cm  der(%d°)=%.0f cm  frente=%.0f cm\n",
                    SERVO_IZQ, izq, SERVO_DER, der, fte);
    } break;

    case 'v':
      if (a > 0) velAvance = constrain((int)a, VELOCIDAD_MIN, 100);
      if (b > 0) velGiro   = constrain((int)b, VELOCIDAD_MIN, 100);
      Serial.printf("avance %d %%, giro %d %%\n", velAvance, velGiro);
      break;

    case 'z':
      if (a > 0 && b > 0) zigzag(a, b);
      else Serial.println("Uso: z largo ancho (metros). Ej: z 2 2");
      break;

    default: Serial.println("Comando no reconocido. Escribe h"); break;
  }
}

// ---------------- Setup / Loop ----------------
void setup() {
  Serial.begin(115200);

  pinMode(PIN_IN1, OUTPUT); pinMode(PIN_IN2, OUTPUT);
  pinMode(PIN_IN3, OUTPUT); pinMode(PIN_IN4, OUTPUT);
  pwmIniciar();
  servoIniciar();
  parar();

  pinMode(PIN_TRIG, OUTPUT);
  pinMode(PIN_ECHO, INPUT);
  pinMode(PIN_ENC_IZQ, INPUT);
  pinMode(PIN_ENC_DER, INPUT);
  attachInterrupt(digitalPinToInterrupt(PIN_ENC_IZQ), isrIzq, RISING);
  attachInterrupt(digitalPinToInterrupt(PIN_ENC_DER), isrDer, RISING);

  Serial.println("\n=== Calibración Smart Air ===");
  ayuda();
  parametros();
}

void loop() {
  if (Serial.available()) {
    String linea = Serial.readStringUntil('\n');
    procesar(linea);
  }
}