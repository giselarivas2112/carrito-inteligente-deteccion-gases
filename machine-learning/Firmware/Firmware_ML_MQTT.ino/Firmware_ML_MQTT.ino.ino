#include <WiFi.h>
#include <WiFiClientSecure.h>
#include <PubSubClient.h>
#include "modelo_riesgo_esp32.h"
#include "modelo_humo_esp32.h"

const char* WIFI_SSID = "Guillermo Rivas";
const char* WIFI_PASS = "enmanuel5forever";

const char* MQTT_HOST = "s88841d9.ala.us-east-1.emqxsl.com";   
const int   MQTT_PORT = 8883;
const char* MQTT_USER = "artefactosuca";
const char* MQTT_PASS = "123456";
const char* MQTT_CLIENT_ID = "smartair_esp32";

const bool PROBAR_SIN_CERTIFICADO = true;

const char* CA_CERT = R"EOF(
-----BEGIN CERTIFICATE-----
PEGA_AQUI_EL_CA_CERTIFICATE_DE_EMQX
-----END CERTIFICATE-----
)EOF";

const char* TOPIC_TELEMETRY = "smartair/telemetry";
const char* TOPIC_COMMAND   = "smartair/command";

const bool DEBUG_AUTO = true;

// ---------- Sensores de gas  ----------
const int PIN_MQ6   = 35;
const int PIN_MQ2   = 32;
const int PIN_MQ135 = 34;
const int PIN_FLAMA = 33;

// ---------- Motores  ----------
const int PIN_IN1 = 13, PIN_IN2 = 25;    
const int PIN_IN3 = 27, PIN_IN4 = 26;     
const int PIN_ENA = 23, PIN_ENB = 18;
const bool INVERTIR_IZQ = true, INVERTIR_DER = true;

// ---------- Ultrasonico, encoders, servo ----------
const int PIN_TRIG = 17, PIN_ECHO = 16;
const int PIN_ENC_IZQ = 21, PIN_ENC_DER = 19;
const int PIN_SERVO = 22;

// ---------- PWM ----------
const int PWM_FREQ = 1000, PWM_RES = 8;
const int CANAL_A = 0, CANAL_B = 1, CANAL_SERVO = 4;   
const int VELOCIDAD_MIN = 35;
const int SERVO_FRENTE = 90, SERVO_IZQ = 180, SERVO_DER = 0;

// ---------- Ajustes del recorrido ----------
const float DIST_FRENTE_CM = 30.0;
const float DIST_DIAG_CM   = 25.0;
const int ANG_DIAG = 35;
const int VEL_AVANCE = 50;
const int VEL_RETRO  = 50;
const int VEL_GIRO   = 55;
const int TIEMPO_RETRO_MS = 600;
const int TIEMPO_GIRO_MS  = 520;
const int SERVO_ESPERA_MS = 140;
const int PULSOS_GIRO_90 = 10;
const float KP_RECTO = 2.0, MAX_AJUSTE = 15.0;
const bool USAR_ENCODERS = true;
const unsigned long ATASCO_MS = 600;

const bool INVERTIR_GIRO_MANUAL = false;

// ---------- Modos del carro ----------
enum ModoAuto { AUTO_OFF = 0, AUTO_RUN = 1, AUTO_PAUSA = 2 };
ModoAuto autoModo = AUTO_OFF;
int velManual = 50;                              
const unsigned long TIMEOUT_COMANDO_MS = 1000;   
const unsigned long AUTO_TIMEOUT_MS = 6000;      
unsigned long ultimoComando = 0;
bool enMovimiento = false;                       
unsigned long ultimoDebug = 0;

// ---------- Reconexion en segundo plano ----------
const unsigned long REINTENTO_WIFI_MS = 10000;
const unsigned long REINTENTO_MQTT_MS = 5000;
unsigned long ultimoIntentoWifi = 0;
unsigned long ultimoIntentoMqtt = 0;
bool sinRedAvisado = false;

// ---------- Encoders ----------
volatile unsigned long pulsosIzq = 0, pulsosDer = 0;
void IRAM_ATTR isrIzq() { pulsosIzq++; }
void IRAM_ATTR isrDer() { pulsosDer++; }
unsigned long ultimoTotal = 0, tUltimoPulso = 0;
long baseIzq = 0, baseDer = 0;

// Una lectura de gas cada 700 ms 
const unsigned long INTERVALO_MS = 700;
const char* NOMBRES_ESTADO[3] = {"Seguro", "Precaucion", "Peligro"};

// ---------- Historial para delta y promedio de 5 lecturas ----------
const int VENTANA = 5;
float histMq2[VENTANA], histMq6[VENTANA], histMq135[VENTANA];
int posHist = 0;
int lecturasHist = 0;
float prevMq2 = 0, prevMq6 = 0, prevMq135 = 0;

// ================== DETECCION DE FUEGO ==================
const int PIN_BUZZER = 14;
const bool BUZZER_ACTIVO_BAJO = true;
const bool DEBUG_LLAMA = true;

const unsigned long LLAMA_MUESTREO_MS = 50;
const int LLAMA_MUESTRAS = 20;
const int LLAMA_UMBRAL_DELTA = 20;
const int LLAMA_RANGO_MIN = 150;
const int LLAMA_CAMBIOS_MIN = 3;
const int LLAMA_MIN_PARA_FUEGO = 3600;
const int LLAMA_CAIDA_BASE_MIN = 2000;
const int LLAMA_CAIDA_PISO = 400;
const int LLAMA_VENTANAS_CONFIRMAR = 2;
const unsigned long LLAMA_LIBERAR_MS = 3000;

bool fuego = false;
unsigned long llamaUltimoMuestreo = 0;
unsigned long llamaUltimaVentanaFuego = 0;
int llamaN = 0, llamaMin = 0, llamaMax = 0, llamaAnterior = -1, llamaDirAnterior = 0, llamaCambios = 0;
long llamaSuma = 0;
int llamaPromAnterior = -1;
bool llamaCaida = false;
int llamaBaseCaida = 0;
int llamaSeguidas = 0;
unsigned long ultimoBuzzer = 0;
bool buzzerEncendido = false;
// =====================================================================

WiFiClientSecure net;
PubSubClient mqtt(net);
unsigned long ultimoEnvio = 0;

// ---------- Encoders ----------
void leerPulsos(long &i, long &d) {
  noInterrupts(); i = pulsosIzq; d = pulsosDer; interrupts();
}
void reiniciarBase() { leerPulsos(baseIzq, baseDer); }

// ---------- Motores (del recorrido) ----------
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

void pwmLado(int lado, int duty) {
#if defined(ESP_ARDUINO_VERSION_MAJOR) && ESP_ARDUINO_VERSION_MAJOR >= 3
  ledcWrite(lado == 0 ? PIN_ENA : PIN_ENB, duty);
#else
  ledcWrite(lado == 0 ? CANAL_A : CANAL_B, duty);
#endif
}

void setLado(int a, int b, int lado, float pct, bool invertir) {
  if (pct == 0) {
    digitalWrite(a, LOW); digitalWrite(b, LOW);
    pwmLado(lado, 0);
    return;
  }
  bool adelante = pct > 0;
  if (invertir) adelante = !adelante;
  digitalWrite(a, adelante ? HIGH : LOW);
  digitalWrite(b, adelante ? LOW : HIGH);
  int v = constrain((int)(fabs(pct) + 0.5), VELOCIDAD_MIN, 100);
  pwmLado(lado, map(v, 0, 100, 0, 255));
}

void motorPct(float izq, float der) {
  setLado(PIN_IN1, PIN_IN2, 0, izq, INVERTIR_IZQ);
  setLado(PIN_IN3, PIN_IN4, 1, der, INVERTIR_DER);
}

void moveStop()     { motorPct(0, 0); }
void moveBackward() { motorPct(-VEL_RETRO, -VEL_RETRO); }
void turnLeft()     { motorPct(-VEL_GIRO, VEL_GIRO); }
void turnRight()    { motorPct(VEL_GIRO, -VEL_GIRO); }

void detener() { moveStop(); enMovimiento = false; }

void moveForward() {
  if (!USAR_ENCODERS) { motorPct(VEL_AVANCE, VEL_AVANCE); return; }
  long i, d;
  leerPulsos(i, d);
  float corr = constrain(KP_RECTO * (float)((i - baseIzq) - (d - baseDer)), -MAX_AJUSTE, MAX_AJUSTE);
  motorPct(VEL_AVANCE - corr, VEL_AVANCE + corr);
}

// ---------- Servicios en segundo plano ----------
void servicios() {
  if (mqtt.connected()) mqtt.loop();
  muestrearLlama();
}

void esperar(unsigned long ms) {
  unsigned long t0 = millis();
  while (millis() - t0 < ms) {
    servicios();
    delay(2);
  }
}

bool autoOk() { return autoModo == AUTO_RUN && !fuego && mqtt.connected(); }

void girar90(bool izquierda, int veces) {
  long i0, d0;
  leerPulsos(i0, d0);
  float objetivo = (float)PULSOS_GIRO_90 * veces;
  unsigned long t0 = millis();
  unsigned long tope = (unsigned long)TIEMPO_GIRO_MS * 2UL * veces;
  if (izquierda) turnLeft(); else turnRight();
  while (millis() - t0 < tope) {
    servicios();
    if (!autoOk()) break;
    if (USAR_ENCODERS) {
      long i, d;
      leerPulsos(i, d);
      if (((i - i0) + (d - d0)) / 2.0 >= objetivo) break;
    } else if (millis() - t0 >= (unsigned long)TIEMPO_GIRO_MS * veces) {
      break;
    }
    delay(2);
  }
  moveStop();
}

// ---------- Servo ----------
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

int sgnServo() { return SERVO_IZQ > SERVO_DER ? 1 : -1; }

// ---------- Ultrasonico ----------
int readPing() {
  digitalWrite(PIN_TRIG, LOW);  delayMicroseconds(2);
  digitalWrite(PIN_TRIG, HIGH); delayMicroseconds(10);
  digitalWrite(PIN_TRIG, LOW);
  unsigned long d = pulseIn(PIN_ECHO, HIGH, 25000);
  if (d == 0) return 250;
  int cm = (int)(d * 0.0343 / 2.0);
  if (cm == 0) cm = 1;
  if (cm > 250) cm = 250;
  return cm;
}

int lookRight() {
  servoAngulo(SERVO_DER);
  esperar(500);
  int cm = readPing();
  esperar(100);
  servoAngulo(SERVO_FRENTE);
  esperar(300);
  return cm;
}

int lookLeft() {
  servoAngulo(SERVO_IZQ);
  esperar(500);
  int cm = readPing();
  esperar(100);
  servoAngulo(SERVO_FRENTE);
  esperar(300);
  return cm;
}

// ---------- Deteccion mientras avanza ----------
int posBarrido = 0;   

bool hayObstaculo() {
  int offset = 0;
  float umbral = DIST_FRENTE_CM;
  if (posBarrido == 1) { offset = ANG_DIAG;  umbral = DIST_DIAG_CM; }
  if (posBarrido == 2) { offset = -ANG_DIAG; umbral = DIST_DIAG_CM; }

  servoAngulo(SERVO_FRENTE + sgnServo() * offset);
  esperar(SERVO_ESPERA_MS);
  int cm = readPing();

  posBarrido = (posBarrido + 1) % 3;
  if (cm < umbral) {
    esperar(30);
    int cm2 = readPing();
    if (cm2 < umbral) {
      Serial.printf("Obstaculo a %d cm\n", cm2);
      return true;
    }
  }
  return false;
}

bool atorado() {
  if (!USAR_ENCODERS) return false;
  unsigned long total = pulsosIzq + pulsosDer;
  if (total != ultimoTotal) {
    ultimoTotal = total;
    tUltimoPulso = millis();
    return false;
  }
  return (millis() - tUltimoPulso > ATASCO_MS);
}

// ---------- Evasion ----------
void evitar() {
  moveStop();
  esperar(300);
  if (!autoOk()) { moveStop(); return; }
  moveBackward();
  esperar(TIEMPO_RETRO_MS);
  moveStop();
  esperar(300);
  if (!autoOk()) { moveStop(); return; }

  int cmRight = lookRight();
  Serial.println(cmRight);
  esperar(300);
  int cmLeft = lookLeft();
  Serial.println(cmLeft);
  esperar(300);
  if (!autoOk()) { moveStop(); return; }

  if (cmLeft < DIST_FRENTE_CM && cmRight < DIST_FRENTE_CM) {
    Serial.println("Sin salida: media vuelta");
    girar90(true, 2);
  } else if (cmLeft > cmRight) {
    girar90(true, 1);
  } else {
    girar90(false, 1);
  }

  moveStop();
  esperar(200);

  posBarrido = 0;
  reiniciarBase();
  ultimoTotal = pulsosIzq + pulsosDer;
  tUltimoPulso = millis();
}

void iniciarAuto() {
  enMovimiento = false;
  posBarrido = 0;
  servoAngulo(SERVO_FRENTE);
  reiniciarBase();
  ultimoTotal = pulsosIzq + pulsosDer;
  tUltimoPulso = millis();
  ultimoComando = millis();
  autoModo = AUTO_RUN;
  Serial.println("AUTO: recorrido en marcha");
}

void apagarAuto() {
  autoModo = AUTO_OFF;
  moveStop();
  servoAngulo(SERVO_FRENTE);
}

// ---------- Buzzer ----------
void buzzerEscribir(bool suena) {
  if (PIN_BUZZER < 0) return;
  digitalWrite(PIN_BUZZER, (suena != BUZZER_ACTIVO_BAJO) ? HIGH : LOW);
}

void apagarBuzzer() {
  buzzerEncendido = false;
  buzzerEscribir(false);
}

// ---------- Sensor de llama ----------
void muestrearLlama() {
  unsigned long ahora = millis();
  if (ahora - llamaUltimoMuestreo < LLAMA_MUESTREO_MS) return;
  llamaUltimoMuestreo = ahora;

  int v = analogRead(PIN_FLAMA);
  if (llamaN == 0) {
    llamaMin = v; llamaMax = v; llamaAnterior = -1; llamaDirAnterior = 0; llamaCambios = 0; llamaSuma = 0;
  }
  if (v < llamaMin) llamaMin = v;
  if (v > llamaMax) llamaMax = v;
  llamaSuma += v;
  if (llamaAnterior >= 0) {
    int d = v - llamaAnterior;
    int dir = d > LLAMA_UMBRAL_DELTA ? 1 : (d < -LLAMA_UMBRAL_DELTA ? -1 : 0);
    if (dir != 0) {
      if (llamaDirAnterior != 0 && dir != llamaDirAnterior) llamaCambios++;
      llamaDirAnterior = dir;
    }
  }
  llamaAnterior = v;
  llamaN++;
  if (llamaN < LLAMA_MUESTRAS) return;

  llamaN = 0;
  int prom = (int)(llamaSuma / LLAMA_MUESTRAS);

  bool caidaBrusca = (llamaPromAnterior >= LLAMA_CAIDA_BASE_MIN) && (llamaMin < LLAMA_CAIDA_PISO);
  if (!llamaCaida && caidaBrusca) {
    llamaCaida = true;
    llamaBaseCaida = llamaPromAnterior;
  } else if (llamaCaida && prom > llamaBaseCaida / 2) {
    llamaCaida = false;
  }
  llamaPromAnterior = prom;

  bool parpadeo = (llamaMax - llamaMin >= LLAMA_RANGO_MIN)
               && (llamaCambios >= LLAMA_CAMBIOS_MIN)
               && (llamaMin < LLAMA_MIN_PARA_FUEGO);

  bool hayLlama = parpadeo || llamaCaida;
  if (hayLlama) {
    llamaSeguidas++;
    llamaUltimaVentanaFuego = ahora;
  } else if (llamaSeguidas > 0) {
    llamaSeguidas--;
  }
  if (!fuego && llamaSeguidas >= LLAMA_VENTANAS_CONFIRMAR) {
    fuego = true;
    detener();
    Serial.println("!!! FUEGO DETECTADO: carro detenido");
  }
  if (fuego && ahora - llamaUltimaVentanaFuego > LLAMA_LIBERAR_MS) {
    fuego = false;
    llamaSeguidas = 0;
    apagarBuzzer();
    Serial.println("Fuego despejado");
  }
  if (DEBUG_LLAMA) {
    Serial.printf("LLAMA min=%d max=%d rango=%d cambios=%d prom=%d caida=%d seguidas=%d fuego=%d\n",
                  llamaMin, llamaMax, llamaMax - llamaMin, llamaCambios, prom,
                  llamaCaida ? 1 : 0, llamaSeguidas, fuego ? 1 : 0);
  }
}

// Promedio de 10 muestras
int leer(int pin) {
  long s = 0;
  for (int i = 0; i < 10; i++) {
    s += analogRead(pin);
    delay(5);
    muestrearLlama();
  }
  return s / 10;
}

float promedio(const float* h, int n) {
  float s = 0;
  for (int i = 0; i < n; i++) s += h[i];
  return s / n;
}

int clasificar(int mq2, int mq6, int mq135, float &media6) {
  float d2   = lecturasHist > 0 ? mq2 - prevMq2 : 0;
  float d6   = lecturasHist > 0 ? mq6 - prevMq6 : 0;
  float d135 = lecturasHist > 0 ? mq135 - prevMq135 : 0;
  prevMq2 = mq2;
  prevMq6 = mq6;
  prevMq135 = mq135;

  histMq2[posHist] = mq2;
  histMq6[posHist] = mq6;
  histMq135[posHist] = mq135;
  posHist = (posHist + 1) % VENTANA;
  if (lecturasHist < VENTANA) lecturasHist++;

  float m2   = promedio(histMq2, lecturasHist);
  float m6   = promedio(histMq6, lecturasHist);
  float m135 = promedio(histMq135, lecturasHist);
  media6 = m6;

  float x[12] = {
    (float)mq2, (float)mq6, (float)mq135, 0,
    d2, d6, d135, 0,
    m2, m6, m135, 0
  };
  int estadoGas = clasificarRiesgoML(x);
  int estadoHumo = clasificarHumoML(x);
  return estadoGas > estadoHumo ? estadoGas : estadoHumo;
}

// ---------- Comandos de la app ----------
void onCommand(char* topic, byte* payload, unsigned int length) {
  String cmd;
  for (unsigned int i = 0; i < length; i++) cmd += (char)payload[i];
  cmd.trim();
  cmd.toUpperCase();
  if (cmd != "AUTO_PING") {
    Serial.print("Comando recibido: ");
    Serial.println(cmd);
  }

  int vel = -1;
  int dosPuntos = cmd.indexOf(':');
  if (dosPuntos >= 0) {
    vel = cmd.substring(dosPuntos + 1).toInt();
    cmd = cmd.substring(0, dosPuntos);
  }

  if (cmd == "RESET") {
    fuego = false;
    llamaSeguidas = 0;
    llamaCaida = false;
    apagarBuzzer();
    Serial.println("Alerta de fuego reiniciada");
    return;
  }
  if (cmd == "AUTO_PING") { ultimoComando = millis(); return; }
  if (cmd == "AUTO_STOP") { apagarAuto(); ultimoComando = millis(); return; }
  if (cmd == "AUTO_PAUSE") {
    if (autoModo == AUTO_RUN) autoModo = AUTO_PAUSA;
    moveStop();
    ultimoComando = millis();
    return;
  }
  if (cmd == "STOP") { detener(); ultimoComando = millis(); return; }

  if (fuego) {
    detener();
    Serial.println("Fuego activo: movimiento bloqueado");
    return;
  }

  if (cmd == "AUTO_START" || cmd == "AUTO_RESUME") { iniciarAuto(); return; }

  if (autoModo == AUTO_RUN) {
    Serial.println("Recorrido automatico en marcha: ignoro comando manual");
    return;
  }

  if (vel >= 0) velManual = constrain(vel, 0, 100);
  bool izqManual  = INVERTIR_GIRO_MANUAL ? (cmd == "RIGHT") : (cmd == "LEFT");
  bool derManual  = INVERTIR_GIRO_MANUAL ? (cmd == "LEFT")  : (cmd == "RIGHT");

  if      (cmd == "FORWARD") motorPct(velManual, velManual);
  else if (cmd == "BACK")    motorPct(-velManual, -velManual);
  else if (izqManual)        motorPct(-velManual, velManual);
  else if (derManual)        motorPct(velManual, -velManual);
  else {
    Serial.println("Comando desconocido, no hago nada");
    return;
  }

  enMovimiento = true;
  ultimoComando = millis();
}

// Conexion
void mantenerConexion() {
  bool wifiOk = WiFi.status() == WL_CONNECTED;

  if (wifiOk && mqtt.connected()) {
    sinRedAvisado = false;
    return;
  }

  if (!sinRedAvisado) {
    sinRedAvisado = true;
    autoModo = AUTO_OFF;
    detener();
    Serial.println("Sin conexion: carro detenido, reintentando en segundo plano");
  }

  unsigned long ahora = millis();

  if (!wifiOk) {
    if (ahora - ultimoIntentoWifi >= REINTENTO_WIFI_MS) {
      ultimoIntentoWifi = ahora;
      WiFi.reconnect();
    }
    return;
  }

  if (ahora - ultimoIntentoMqtt >= REINTENTO_MQTT_MS) {
    ultimoIntentoMqtt = ahora;
    if (mqtt.connect(MQTT_CLIENT_ID, MQTT_USER, MQTT_PASS)) {
      mqtt.subscribe(TOPIC_COMMAND, 1);
      Serial.println("MQTT reconectado");
    }
  }
}

void setup() {
  Serial.begin(115200);
  analogReadResolution(12);

  pinMode(PIN_IN1, OUTPUT); pinMode(PIN_IN2, OUTPUT);
  pinMode(PIN_IN3, OUTPUT); pinMode(PIN_IN4, OUTPUT);
  pinMode(PIN_TRIG, OUTPUT);
  pinMode(PIN_ECHO, INPUT);
  pinMode(PIN_ENC_IZQ, INPUT);
  pinMode(PIN_ENC_DER, INPUT);
  attachInterrupt(digitalPinToInterrupt(PIN_ENC_IZQ), isrIzq, RISING);
  attachInterrupt(digitalPinToInterrupt(PIN_ENC_DER), isrDer, RISING);

  pwmIniciar();
  servoIniciar();
  moveStop();
  if (PIN_BUZZER >= 0) { pinMode(PIN_BUZZER, OUTPUT); apagarBuzzer(); }

  WiFi.mode(WIFI_STA);
  WiFi.setAutoReconnect(true);
  WiFi.begin(WIFI_SSID, WIFI_PASS);
  configTime(0, 0, "pool.ntp.org");

  if (PROBAR_SIN_CERTIFICADO) {
    net.setInsecure();
  } else {
    net.setCACert(CA_CERT);
  }

  mqtt.setServer(MQTT_HOST, MQTT_PORT);
  mqtt.setCallback(onCommand);
  mqtt.setBufferSize(512);
  mqtt.setSocketTimeout(3);

  reiniciarBase();
  tUltimoPulso = millis();
}

void loop() {
  mantenerConexion();
  if (mqtt.connected()) mqtt.loop();
  muestrearLlama();

  if (fuego) {
    if (autoModo != AUTO_OFF) { apagarAuto(); }
    if (enMovimiento) detener();
    if (PIN_BUZZER >= 0 && millis() - ultimoBuzzer >= 300) {
      ultimoBuzzer = millis();
      buzzerEncendido = !buzzerEncendido;
      buzzerEscribir(buzzerEncendido);
    }
  } else if (buzzerEncendido) {
    apagarBuzzer();
  }

  if (enMovimiento && millis() - ultimoComando > TIMEOUT_COMANDO_MS) {
    detener();
    Serial.println("Sin comandos: frenado por seguridad");
  }
  if (autoModo == AUTO_RUN && millis() - ultimoComando > AUTO_TIMEOUT_MS) {
    autoModo = AUTO_PAUSA;
    moveStop();
    Serial.println("Sin senal de la app: recorrido en pausa");
  }

  if (DEBUG_AUTO && millis() - ultimoDebug >= 1000) {
    ultimoDebug = millis();
    Serial.printf("ESTADO modo=%d (0=off 1=run 2=pausa) fuego=%d manual=%d red=%d\n",
                  (int)autoModo, fuego ? 1 : 0, enMovimiento ? 1 : 0, mqtt.connected() ? 1 : 0);
  }

  // Telemetria
  unsigned long ahora = millis();
  if (ahora - ultimoEnvio >= INTERVALO_MS) {
    ultimoEnvio = ahora;

    int mq6   = leer(PIN_MQ6);
    int mq2   = leer(PIN_MQ2);
    int mq135 = leer(PIN_MQ135);
    int flama = leer(PIN_FLAMA);

    float media6 = 0;
    int clase = clasificar(mq2, mq6, mq135, media6);

    char payload[200];
    snprintf(payload, sizeof(payload),
             "{\"mq2\":%d,\"mq6\":%d,\"mq135\":%d,\"flame\":%d,\"estado\":\"%s\",\"fire\":%d,\"auto\":%d}",
             mq2, mq6, mq135, flama, NOMBRES_ESTADO[clase], fuego ? 1 : 0, (int)autoModo);

    if (mqtt.connected()) mqtt.publish(TOPIC_TELEMETRY, payload);
    Serial.print(payload);
    Serial.print("  | media5_MQ6=");
    Serial.println(media6, 0);
  }

  // Recorrido autonomo
  if (autoModo == AUTO_RUN && !fuego) {
    moveForward();

    if (hayObstaculo()) {
      evitar();
      return;
    }

    if (atorado()) {
      Serial.println("Atorado: evado");
      evitar();
    }
  }
}