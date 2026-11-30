# SmartAir

## Descripción
SmartAir es un prototipo de vehículo inteligente que permite detectar condiciones relacionadas con gases, humo y fuego mediante sensores y modelos de aprendizaje automático. Utiliza un ESP32 para procesar las lecturas y enviar los resultados a una aplicación Android.

## Tecnologías y componentes
- ESP32
- Sensores MQ-2, MQ-6 y MQ-135
- Sensor de llama
- Driver de motores L298N
- Python y Scikit-learn
- MQTT y EMQX Cloud
- Kotlin y Jetpack Compose
- Node.js y Express
- PostgreSQL

## Funcionamiento
1. Los sensores capturan las condiciones del ambiente.
2. El ESP32 procesa las lecturas.
3. Los modelos de aprendizaje automático clasifican el nivel de riesgo.
4. Los resultados se envían mediante MQTT.
5. La aplicación Android recibe y muestra la información.

## Clasificación de riesgos
El sistema utiliza tres estados:
- Seguro
- Precaución
- Peligro

## Importante
SmartAir es un prototipo académico y experimental. No sustituye equipos certificados de detección de gases ni sistemas de seguridad industrial.

## Autores
Proyecto desarrollado para la asignatura Programación de Artefactos, de la Universidad Centroamericana José Simeón Cañas (UCA).