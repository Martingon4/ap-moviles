// Copia este archivo como "config.h" (en la misma carpeta) y pon tus datos.
// config.h no se sube a GitHub.
#pragma once

// WiFi (la misma red que la PC donde corre el backend; la ESP32 solo usa 2.4 GHz)
#define WIFI_SSID "nombre-de-tu-wifi"
#define WIFI_PASS "contraseña-de-tu-wifi"

// IP de la PC donde corre Mosquitto
#define MQTT_HOST "192.168.100.49"
#define MQTT_PORT 1883

// ID del dispositivo: se copia del detalle del dispositivo en la app
#define DEVICE_ID "pega-aqui-el-id-del-dispositivo"
