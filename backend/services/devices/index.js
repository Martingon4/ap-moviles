import mqtt from 'mqtt';
import { z } from 'zod';
import { crearApp, manejarErrores, HttpError } from '../../common/http.js';
import { db, datos } from '../../common/supabase.js';
import { requiereAuth, requiereInterno } from '../../common/auth.js';
import { validar } from '../../common/validate.js';

const app = crearApp('devices-service');

const mqttClient = mqtt.connect(process.env.MQTT_URL);
mqttClient.on('connect', () => console.log('devices-service conectado a MQTT'));
mqttClient.on('error', (e) => console.error('MQTT:', e.message));

const crearSchema = z.object({
  nombre: z.string().trim().min(2).max(60),
  ubicacion: z.string().trim().max(100).optional(),
  umbral_humedad: z.number().int().min(0).max(100).default(30),
  riego_auto: z.boolean().default(false),
});
const editarSchema = crearSchema.partial();
const bombaSchema = z.object({ accion: z.enum(['ON', 'OFF']) });
const estadoSchema = z.object({
  online: z.boolean().optional(),
  bomba_encendida: z.boolean().optional(),
  last_seen: z.string().datetime().optional(),
});

async function buscar(id, userId) {
  if (!z.string().uuid().safeParse(id).success) throw new HttpError(404, 'Dispositivo no encontrado');
  let q = db.from('devices').select().eq('id', id);
  if (userId) q = q.eq('user_id', userId);
  const device = datos(await q.maybeSingle());
  if (!device) throw new HttpError(404, 'Dispositivo no encontrado');
  return device;
}

// El estado se actualiza con la telemetría enviada por la placa.
async function enviarBomba(device, accion) {
  if (!device.online) throw new HttpError(409, 'El dispositivo está desconectado');
  if (!mqttClient.connected) throw new HttpError(503, 'Broker MQTT no disponible');
  await new Promise((ok, fallo) =>
    mqttClient.publish(`riego/${device.id}/cmd`, accion, { qos: 1 }, (e) => (e ? fallo(e) : ok())),
  );
  return device;
}

const operacionesPorDispositivo = new Map();

async function ordenarOperacion(id, operar) {
  const anterior = operacionesPorDispositivo.get(id) ?? Promise.resolve();
  const actual = anterior.catch(() => {}).then(operar);
  operacionesPorDispositivo.set(id, actual);
  try {
    return await actual;
  } finally {
    if (operacionesPorDispositivo.get(id) === actual) operacionesPorDispositivo.delete(id);
  }
}

// ---- Rutas internas (solo otros microservicios) ----
app.get('/internal/devices/:id', requiereInterno, async (req, res) => {
  res.json(await buscar(req.params.id));
});

app.patch('/internal/devices/:id/estado', requiereInterno, async (req, res) => {
  const cambios = validar(estadoSchema, req.body);
  res.json(datos(await db.from('devices').update(cambios).eq('id', req.params.id).select().single()));
});

app.post('/internal/devices/:id/bomba', requiereInterno, async (req, res) => {
  const { accion } = validar(bombaSchema, req.body);
  res.json(await ordenarOperacion(req.params.id, async () => {
    const device = await buscar(req.params.id);
    if (!device.riego_auto || device.bomba_encendida === (accion === 'ON')) return device;
    return enviarBomba(device, accion);
  }));
});

// ---- Rutas públicas (con JWT) ----
app.use('/devices', requiereAuth);

// RF02: registrar, consultar y administrar dispositivos
app.post('/devices', async (req, res) => {
  const nuevo = validar(crearSchema, req.body);
  const device = datos(await db.from('devices').insert({ ...nuevo, user_id: req.user.id }).select().single());
  res.status(201).json(device);
});

app.get('/devices', async (req, res) => {
  res.json(datos(await db.from('devices').select().eq('user_id', req.user.id).order('created_at')));
});

app.get('/devices/:id', async (req, res) => {
  res.json(await buscar(req.params.id, req.user.id));
});

// RF07: configurar umbral y modo automático
app.patch('/devices/:id', async (req, res) => {
  const cambios = validar(editarSchema, req.body);
  res.json(await ordenarOperacion(req.params.id, async () => {
    await buscar(req.params.id, req.user.id);
    return datos(await db.from('devices').update(cambios).eq('id', req.params.id).select().single());
  }));
});

app.delete('/devices/:id', async (req, res) => {
  await buscar(req.params.id, req.user.id);
  datos(await db.from('devices').delete().eq('id', req.params.id));
  res.status(204).end();
});

// RF09: acción de control manual
app.post('/devices/:id/bomba', async (req, res) => {
  const { accion } = validar(bombaSchema, req.body);
  res.json(await ordenarOperacion(req.params.id, async () => {
    let device = await buscar(req.params.id, req.user.id);
    if (accion === 'OFF' && device.riego_auto) {
      // Pausa el riego antes de enviar OFF, incluso si la placa acaba de perder la conexión.
      device = datos(await db.from('devices').update({ riego_auto: false })
        .eq('id', device.id).select().single());
    }
    return enviarBomba(device, accion);
  }));
});

manejarErrores(app);
const puerto = process.env.DEVICES_PORT || 3002;
app.listen(puerto, () => console.log(`devices-service en :${puerto}`));
