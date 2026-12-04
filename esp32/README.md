# ESP32: riego automático

El sketch `riego_esp32/riego_esp32.ino` hace lo mismo que `backend/simulator/sensor.js`, pero con el sensor y la bomba reales.

## Conexiones

| Componente | Pin del componente | Conectar a |
|---|---|---|
| Sensor con salida digital | VCC | 3V3 de la ESP32 |
| | GND | GND de la ESP32 |
| | DO | GPIO 34 |
| MOSFET de canal N | Compuerta | GPIO 13 (con resistencia de 220 Ω) |
| | Fuente | GND común de la ESP32 y de la fuente de la bomba |
| | Drenador | − de la bomba |
| Bomba | + | + de su propia fuente |

- La bomba usa su propia fuente. Coloca un diodo de protección en paralelo con la bomba, con la franja hacia el positivo.
- La salida DO del sensor debe ser de 3.3 V como máximo.

## Configuración

1. En Arduino IDE instala la librería **PubSubClient** (Nick O'Leary) desde el Gestor de librerías.
2. Copia `config.example.h` como `config.h` en la misma carpeta y pon tu WiFi (2.4 GHz), la IP de la PC y el ID del dispositivo (se copia del detalle en la app). `config.h` no se sube a GitHub.
3. Placa: **ESP32 Dev Module**. Sube el sketch y abre el Monitor Serie a 115200.

## Lectura del sensor

El sensor digital distingue seco y húmedo. La app muestra esos estados como `0 %` y `100 %`. Si el Monitor Serie muestra los estados invertidos, cambia `NIVEL_SECO` a `LOW` y vuelve a cargar el sketch.

## Seguridad

- La bomba arranca apagada.
- Si se pierde el WiFi o el broker, la bomba se apaga.
- La bomba se apaga sola tras 60 s encendida (`BOMBA_MAX_MS`), aunque no llegue el comando OFF.
