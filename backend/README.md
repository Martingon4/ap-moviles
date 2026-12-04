# Riego automático: backend

Microservicios en Node.js + Express. Comunicación IoT por MQTT. Base de datos en Supabase (Postgres).

```
ESP32 --MQTT--> Mosquitto <--MQTT--> telemetry-service
                                     devices-service
Android --HTTP--> gateway :3000 --> auth :3001 | devices :3002 | telemetry :3003 | alerts :3004
                                          \________ Supabase ________/
```

| Servicio | Responsabilidad | Requisitos |
|---|---|---|
| auth | registro, login, JWT | RF01 |
| devices | CRUD de dispositivos, umbral, comando de bomba (publica MQTT), estado en línea | RF02, RF07, RF09, RF10 |
| telemetry | recibe lecturas MQTT, las guarda, consulta, estadísticas, CSV, regla de riego | RF03 a RF06 |
| alerts | crea y lista alertas | RF08 |
| gateway | entrada única, rate limit, proxy | seguridad |

Extras: reporte CSV y notificaciones (la app consulta `/api/alertas?leida=false`).

## Puesta en marcha

1. Supabase: crea un proyecto y ejecuta `db/schema.sql` en el SQL Editor.
2. `cp .env.example .env` y completa `SUPABASE_URL`, `SUPABASE_SERVICE_KEY` (service_role), `JWT_SECRET`, `INTERNAL_KEY`.
3. Broker: `docker compose up -d` (Mosquitto en :1883). Sin Docker, instala Mosquitto y usa `mosquitto/mosquitto.conf`.
4. `npm install` y `npm start` (levanta los 5 servicios). `npm test` corre las pruebas de la regla de riego.
5. Sin ESP32 a mano: `npm run simulador -- <deviceId>`.

## Protocolo MQTT

| Tópico | Dirección | Payload |
|---|---|---|
| `riego/<deviceId>/humedad` | ESP32 → backend | `{"humedad": 45.5, "bomba": false}` |
| `riego/<deviceId>/status` | ESP32 → backend | `online` / `offline` (retained; `offline` como Last Will) |
| `riego/<deviceId>/cmd` | backend → ESP32 | `ON` / `OFF` |

`<deviceId>` es el UUID que devuelve `POST /api/devices`.

## Regla de riego

Si `humedad < umbral`: se crea una alerta (máx. una cada 5 min) y, con `riego_auto`, se enciende la bomba.
En modo automático, la bomba se apaga cuando `humedad >= umbral + 10`.
El botón **Apagar** desactiva el riego automático y envía `OFF`. Puedes reactivar el riego desde la configuración del dispositivo. La app confirma el estado con la siguiente lectura de la ESP32.

## API (todas con `Authorization: Bearer <token>`, salvo auth)

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/auth/register` | `{nombre, email, password}` → `{token, usuario}`. Correo válido y contraseña de al menos 6 caracteres, con mayúscula, número y símbolo. Límite de 72 bytes en UTF-8 |
| POST | `/api/auth/login` | `{email, password}` → `{token, usuario}` |
| GET | `/api/auth/me` | usuario actual |
| GET, POST | `/api/devices` | listar / crear `{nombre, ubicacion?, umbral_humedad?, riego_auto?}` |
| GET, PATCH, DELETE | `/api/devices/:id` | consultar / editar umbral y modo / borrar |
| POST | `/api/devices/:id/bomba` | `{accion: "ON" \| "OFF"}`. 409 si el dispositivo está desconectado |
| GET | `/api/mediciones?deviceId=&limit=` | historial |
| GET | `/api/mediciones/actual?deviceId=` | última medición, `online`, `bomba_encendida` |
| GET | `/api/mediciones/estadisticas?deviceId=&horas=24` | mínima, máxima, promedio |
| GET | `/api/mediciones/reporte.csv?deviceId=&horas=24` | descarga CSV |
| GET | `/api/alertas?deviceId=&leida=false` | alertas |
| PATCH | `/api/alertas/:id/leida` | marcar como leída |

Errores: JSON `{"error": "..."}` con 400 (datos), 401 (token), 404, 409, 503 (servicio o broker caído).

## Probar la API con Postman

1. Con `npm start` en ejecución, abre la raíz del proyecto en el modo local de Postman. La configuración de `.postman/` apunta a la [colección YAML v3](postman/Riego%20ESP32%20-%20API%20REST/) y al [entorno local](postman/Riego%20ESP32%20local.environment.yaml).
2. Selecciona el entorno **Riego ESP32 local**. `baseUrl` queda en `http://localhost:3000` si Postman corre en la misma computadora que el backend. Si corre en otra, usa la IP de la computadora que ejecuta Node.js. Guarda `correo` y `contrasena` de una cuenta de prueba como valores locales del entorno.
3. En **Pruebas de lectura**, envía las primeras cuatro solicitudes en orden. El login guarda el token para las demás peticiones. Copia el `id` de un dispositivo devuelto por **Listar dispositivos** a `deviceId`. Ejecuta el resto de la carpeta y revisa **Test Results**.
4. Para ensayar el control MQTT, pon `permitirSimulador` en `true`, envía **Crear dispositivo para simulador** y ejecuta `npm run simulador -- <testDeviceId>` desde la carpeta del backend con el UUID recién generado. Cuando esté en línea, envía **Encender bomba simulada** y **Apagar bomba simulada** por separado. Espera una nueva lectura y envía **Confirmar apagado por telemetría**. El `200` del comando indica que se publicó en el broker. La telemetría confirma el estado.
5. Si necesitas probar registro, usa un correo nuevo, activa `permitirRegistro` y envía **Registrar cuenta de prueba**. Deja `permitirRegistro` y `permitirSimulador` en `false` al terminar.

## Seguridad

Contraseñas con bcrypt, JWT de 8 h, validación con zod, rutas `/internal` protegidas por `INTERNAL_KEY` y no expuestas por el gateway, RLS activo en Supabase, rate limit. Mosquitto está abierto solo para desarrollo.
