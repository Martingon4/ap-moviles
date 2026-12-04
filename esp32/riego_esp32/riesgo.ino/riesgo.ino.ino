#include <WiFi.h>
#include <PubSubClient.h>
#include "config.h"

const int PIN_SENSOR = 14;
const int PIN_MOSFET = 26;

void setup() {
  Serial.begin(115200);

  pinMode(PIN_SENSOR, INPUT);
  pinMode(PIN_MOSFET, OUTPUT);

  digitalWrite(PIN_MOSFET, LOW);
}

void loop() {
  int sensor = digitalRead(PIN_SENSOR);

  if (sensor == HIGH) {
    digitalWrite(PIN_MOSFET, HIGH);
    Serial.println("Suelo seco: bomba encendida");
  } else {
    digitalWrite(PIN_MOSFET, LOW);
    Serial.println("Suelo húmedo: bomba apagada");
  }

  delay(1000);
}