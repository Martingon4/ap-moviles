// Riego automático con ESP32
// Lee el sensor capacitivo de humedad, publica la lectura por MQTT
// y enciende o apaga la bomba (relé) cuando el backend lo ordena.
//
// Tópicos (los mismos que usa el simulador):
//   riego/<ID>/humedad         -> {"humedad":45.5,"bomba":false}   (cada 3 s)
//   riego/<ID>/status   -> "online" / "offline"             (retenido)
//   riego/<ID>/cmd      <- "ON" / "OFF"                     (comando de la bomba)
//
// Librería necesaria: PubSubClient (Nick O'Leary), desde el Gestor de librerías.

#include <WiFi.h>
#include <PubSubClient.h>
#include "config.h"

// ---------- Pines ----------
const int PIN_SENSOR = 34;  // AOUT del sensor. Usa un pin ADC1 (32-39): ADC2 no funciona con WiFi encendido
const int PIN_RELE = 13;    // IN del módulo de relé

// La mayoría de los módulos de relé se activan con LOW. Si el tuyo se activa con HIGH, cambia a false.
const bool RELE_ACTIVO_EN_BAJO = true;

// ---------- Calibración del sensor ----------
// Mira el "valor crudo" en el Monitor Serie:
//   SECO   = sensor al aire
//   MOJADO = sensor dentro de un vaso con agua (sin mojar la parte de arriba)
const int VALOR_SECO = 3000;
const int VALOR_MOJADO = 1200;

// ---------- Seguridad ----------
// Si la bomba lleva encendida más de este tiempo, se apaga sola (por si se pierde la conexión).
const unsigned long BOMBA_MAX_MS = 60000;
const unsigned long INTERVALO_LECTURA_MS = 3000;

WiFiClient wifiClient;
PubSubClient mqtt(wifiClient);

String topicHumedad = String("riego/") + DEVICE_ID + "/humedad";
String topicStatus = String("riego/") + DEVICE_ID + "/status";
String topicCmd = String("riego/") + DEVICE_ID + "/cmd";

bool bombaEncendida = false;
unsigned long bombaEncendidaDesde = 0;
unsigned long ultimaLectura = 0;

void setBomba(bool encender) {
  bombaEncendida = encender;
  if (encender) bombaEncendidaDesde = millis();
  bool nivel = RELE_ACTIVO_EN_BAJO ? !encender : encender;
  digitalWrite(PIN_RELE, nivel ? HIGH : LOW);
  Serial.println(encender ? "Bomba ENCENDIDA" : "Bomba APAGADA");
}

// Llega un comando desde el backend
void alRecibirMensaje(char* topic, byte* payload, unsigned int largo) {
  String comando;
  for (unsigned int i = 0; i < largo; i++) comando += (char)payload[i];
  Serial.println("Comando recibido: " + comando);

  if (comando == "ON") setBomba(true);
  else if (comando == "OFF") setBomba(false);
}

void conectarWiFi() {
  if (WiFi.status() == WL_CONNECTED) return;
  Serial.print("Conectando a WiFi");
  WiFi.mode(WIFI_STA);
  WiFi.begin(WIFI_SSID, WIFI_PASS);
  while (WiFi.status() != WL_CONNECTED) {
    delay(500);
    Serial.print(".");
  }
  Serial.println();
  Serial.print("WiFi conectado, IP: ");
  Serial.println(WiFi.localIP());
}

void conectarMQTT() {
  while (!mqtt.connected()) {
    Serial.print("Conectando a MQTT...");
    String clientId = String("esp32-") + DEVICE_ID;
    // Last Will: si la ESP32 se apaga o pierde conexión, el broker publica "offline"
    if (mqtt.connect(clientId.c_str(), topicStatus.c_str(), 1, true, "offline")) {
      Serial.println(" conectado");
      mqtt.publish(topicStatus.c_str(), "online", true);
      mqtt.subscribe(topicCmd.c_str(), 1);
    } else {
      Serial.print(" falló, código ");
      Serial.println(mqtt.state());
      delay(3000);
    }
  }
}

float leerHumedad() {
  // Promedio de 10 lecturas para quitar ruido
  long suma = 0;
  for (int i = 0; i < 10; i++) {
    suma += analogRead(PIN_SENSOR);
    delay(10);
  }
  int crudo = suma / 10;

  float humedad = (float)(VALOR_SECO - crudo) * 100.0 / (VALOR_SECO - VALOR_MOJADO);
  humedad = constrain(humedad, 0, 100);

  Serial.print("Valor crudo: ");
  Serial.print(crudo);
  Serial.print("  Humedad: ");
  Serial.print(humedad, 1);
  Serial.println(" %");
  return humedad;
}

void setup() {
  Serial.begin(115200);
  pinMode(PIN_RELE, OUTPUT);
  setBomba(false);  // arranca siempre con la bomba apagada

  conectarWiFi();
  mqtt.setServer(MQTT_HOST, MQTT_PORT);
  mqtt.setCallback(alRecibirMensaje);
}

void loop() {
  if (WiFi.status() != WL_CONNECTED || !mqtt.connected()) {
    // Sin conexión nadie puede apagarla: por seguridad se apaga
    if (bombaEncendida) setBomba(false);
    conectarWiFi();
    conectarMQTT();
  }
  mqtt.loop();

  if (bombaEncendida && millis() - bombaEncendidaDesde > BOMBA_MAX_MS) {
    Serial.println("Tiempo máximo de riego alcanzado");
    setBomba(false);
  }

  if (millis() - ultimaLectura >= INTERVALO_LECTURA_MS) {
    ultimaLectura = millis();
    float humedad = leerHumedad();

    char mensaje[64];
    snprintf(mensaje, sizeof(mensaje), "{\"humedad\":%.1f,\"bomba\":%s}",
             humedad, bombaEncendida ? "true" : "false");
    mqtt.publish(topicHumedad.c_str(), mensaje);
  }
}
