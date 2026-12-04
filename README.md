# RAMJE

RAMJE permite consultar la humedad del suelo y controlar una bomba de riego desde Android. La ESP32 o el simulador envía lecturas por MQTT a Mosquitto. Los microservicios de Node.js guardan las mediciones en PostgreSQL (Supabase) y las exponen a la app mediante una API REST.

El [expediente técnico](docs/RAMJE.tex) describe la arquitectura, los requisitos, la instalación y las pruebas. El [proyecto LaTeX para Overleaf](docs/RAMJE-LaTeX.zip) incluye las figuras y capturas de Postman.

## Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF01 | Registrar usuarios e iniciar sesión. |
| RF02 | Registrar, consultar y configurar dispositivos. |
| RF03 | Recibir lecturas de la ESP32 o del simulador por MQTT. |
| RF04 | Guardar mediciones en PostgreSQL. |
| RF05 | Consultar la medición actual y el historial. |
| RF06 | Mostrar gráficas y estadísticas de humedad. |
| RF07 | Configurar el umbral de humedad y el modo automático. |
| RF08 | Generar alertas cuando la humedad baja del umbral. |
| RF09 | Enviar órdenes de encendido y apagado a la bomba. |
| RF10 | Mostrar si el dispositivo está en línea. |

También se pueden exportar mediciones en CSV y marcar alertas como leídas.

## Requerimientos no funcionales

| Característica | Criterio |
|---|---|
| Usabilidad | Mostrar el estado del dispositivo y avisos claros. |
| Seguridad | Validar entradas, autenticar con JWT y limitar el acceso a los datos del propietario. |
| Disponibilidad | Informar fallos de conexión y apagar la bomba si la ESP32 los detecta. |
| Rendimiento | Limitar el historial e indexar las mediciones por dispositivo y fecha. |
| Mantenibilidad y escala | Separar responsabilidades por servicio e identificar los dispositivos por UUID. |
| Compatibilidad | Ejecutar la app en Android API 24 o posterior. |
| Calidad | Probar las reglas de riego y los endpoints. |

## Cómo ejecutar el proyecto

**Backend.** Se requiere Node.js 22 o posterior, Docker con Compose y un proyecto Supabase. Ejecuta [schema.sql](backend/db/schema.sql) en el editor SQL de Supabase. Desde la raíz del repositorio, ejecuta estos comandos para crear la configuración local.

```bash
cd backend
cp .env.example .env
```

Completa en ese archivo la URL y la clave secreta de Supabase. Genera dos valores independientes con `openssl rand -hex 32` para `JWT_SECRET` e `INTERNAL_KEY`. En la misma terminal, ejecuta los comandos de arranque.

```bash
docker compose up -d
npm ci
npm start
```

`npm ci` instala las versiones fijadas en `package-lock.json`. `npm start` arranca los cinco servicios. Comprueba el gateway con `curl http://localhost:3000/health`.

**Android.** Abre el proyecto en Android Studio con JDK 17 o posterior y Android SDK 35. En `app/build.gradle.kts` configura `BASE_URL` con `http://IP_DE_LA_PC:3000/api/` para un teléfono que pueda acceder a la PC, o con `http://10.0.2.2:3000/api/` para el emulador estándar. Sincroniza Gradle y ejecuta el módulo `app`. Inicia sesión, registra un dispositivo y copia su UUID.

**ESP32 o simulador.** Para la placa, sigue la [guía de Arduino](esp32/README.md) y configura el Wi-Fi, la IP del broker y el UUID en `config.h`. Para simular lecturas, abre otra terminal en `backend/` y ejecuta `npm run simulador -- UUID_DEL_DISPOSITIVO` con el UUID registrado.

## Pruebas y recursos

- Ejecuta `npm test` desde `backend/` para comprobar las reglas de riego.
- Consulta la [documentación de la API y la guía de Postman](backend/README.md). Las [capturas de Postman](docs/figuras/) muestran la comprobación del gateway, el inicio de sesión, la consulta de sesión y la lista de dispositivos.
- Guarda las credenciales reales en `backend/.env` y `esp32/riego_esp32/config.h`. Para compartir la configuración, usa los archivos [`.env.example`](backend/.env.example) y [`config.example.h`](esp32/riego_esp32/config.example.h).
