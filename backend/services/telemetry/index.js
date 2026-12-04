import mqtt from 'mqtt';
import { z } from 'zod';
import { crearApp, manejarErrores, llamarServicio, dispositivoDelUsuario } from '../../common/http.js';
import { db, datos } from '../../common/supabase.js';
import { requiereAuth } from '../../common/auth.js';
import { validar } from '../../common/validate.js';
import { evaluarRiego } from './reglas.js';

const app = crearApp('telemetry-service');
const { DEVICES_URL, ALERTS_URL } = process.env;
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

// ---------- MQTT: recepción de datos del ESP32 (RF03, RF04) ----------
// riego/<deviceId>/humedad  -> {"humedad": 45.5, "bomba": false}
// riego/<deviceId>/status   -> "online" | "offline" (retained, offline vía Last Will)
const lecturaSchema = z.object({
  humedad: z.number().min(0).max(100),
  bomba: z.boolean().optional(),
});

const client = mqtt.connect(process.env.MQTT_URL);
client.on('error', (e) => console.error('MQTT:', e.message));
client.on('connect', () => {
  client.subscribe(['riego/+/humedad', 'riego/+/status'], { qos: 1 });
  console.log('telemetry-service suscrito a MQTT');
});

client.on('message', async (topic, payload) => {
  const [, deviceId, tipo] = topic.split('/');
  if (!UUID.test(deviceId)) return;
  try {
    if (tipo === 'status') {
      await llamarServicio(`${DEVICES_URL}/internal/devices/${deviceId}/estado`, 'PATCH', {
        online: payload.toString() === 'online',
      });
    } else if (tipo === 'humedad') {
      await procesarLectura(deviceId, JSON.parse(payload.toString()));
    }
  } catch (e) {
    console.error(`Mensaje ignorado (${topic}):`, e.message);
  }
});

async function procesarLectura(deviceId, bruto) {
  const lectura = lecturaSchema.parse(bruto);
  datos(await db.from('mediciones').insert({ device_id: deviceId, humedad: lectura.humedad }));

  // Una lectura implica que el dispositivo está en línea.
  const estado = { online: true, last_seen: new Date().toISOString() };
  if (lectura.bomba !== undefined) estado.bomba_encendida = lectura.bomba;
  const device = await llamarServicio(`${DEVICES_URL}/internal/devices/${deviceId}/estado`, 'PATCH', estado);

  const accion = evaluarRiego({
    humedad: lectura.humedad,
    umbral: device.umbral_humedad,
    riegoAuto: device.riego_auto,
    bomba: device.bomba_encendida,
  });

  if (accion.alerta) {
    await llamarServicio(`${ALERTS_URL}/internal/alertas`, 'POST', {
      user_id: device.user_id,
      device_id: deviceId,
      tipo: accion.alerta,
      mensaje: `Humedad baja en ${device.nombre}: ${lectura.humedad}% (umbral ${device.umbral_humedad}%)`,
      valor: lectura.humedad,
    });
  }
  if (accion.bomba) {
    await llamarServicio(`${DEVICES_URL}/internal/devices/${deviceId}/bomba`, 'POST', { accion: accion.bomba });
  }
}

// ---------- REST: consulta de mediciones (RF05, RF06) ----------
app.use('/mediciones', requiereAuth);

const consultaSchema = z.object({
  deviceId: z.string().uuid(),
  limit: z.coerce.number().int().min(1).max(500).default(100),
  horas: z.coerce.number().min(1).max(720).default(24),
});

// Historial reciente, más nuevo primero
app.get('/mediciones', async (req, res) => {
  const { deviceId, limit } = validar(consultaSchema, req.query);
  await dispositivoDelUsuario(deviceId, req.user.id);
  const filas = datos(
    await db.from('mediciones').select('humedad, created_at').eq('device_id', deviceId)
      .order('created_at', { ascending: false }).limit(limit),
  );
  res.json(filas);
});

// Medición actual
app.get('/mediciones/actual', async (req, res) => {
  const { deviceId } = validar(consultaSchema, req.query);
  const device = await dispositivoDelUsuario(deviceId, req.user.id);
  const fila = datos(
    await db.from('mediciones').select('humedad, created_at').eq('device_id', deviceId)
      .order('created_at', { ascending: false }).limit(1).maybeSingle(),
  );
  res.json({ medicion: fila, online: device.online, bomba_encendida: device.bomba_encendida });
});

// Estadísticas de las últimas N horas
app.get('/mediciones/estadisticas', async (req, res) => {
  const { deviceId, horas } = validar(consultaSchema, req.query);
  await dispositivoDelUsuario(deviceId, req.user.id);
  const desde = new Date(Date.now() - horas * 3600_000).toISOString();
  const filas = datos(
    await db.from('mediciones').select('humedad').eq('device_id', deviceId).gte('created_at', desde).limit(10000),
  );
  const valores = filas.map((f) => Number(f.humedad));
  if (!valores.length) return res.json({ horas, total: 0, minima: null, maxima: null, promedio: null });
  const suma = valores.reduce((a, b) => a + b, 0);
  res.json({
    horas,
    total: valores.length,
    minima: Math.min(...valores),
    maxima: Math.max(...valores),
    promedio: Number((suma / valores.length).toFixed(2)),
  });
});

// Funcionalidad adicional: reporte CSV
app.get('/mediciones/reporte.csv', async (req, res) => {
  const { deviceId, horas } = validar(consultaSchema, req.query);
  const device = await dispositivoDelUsuario(deviceId, req.user.id);
  const desde = new Date(Date.now() - horas * 3600_000).toISOString();
  const filas = datos(
    await db.from('mediciones').select('humedad, created_at').eq('device_id', deviceId)
      .gte('created_at', desde).order('created_at').limit(10000),
  );
  const csv = ['fecha,humedad', ...filas.map((f) => `${f.created_at},${f.humedad}`)].join('\n');
  res.type('text/csv').attachment(`reporte-${device.nombre.replace(/[^\w-]/g, '_')}.csv`).send(csv);
});

manejarErrores(app);
const puerto = process.env.TELEMETRY_PORT || 3003;
app.listen(puerto, () => console.log(`telemetry-service en :${puerto}`));
