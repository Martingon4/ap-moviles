import { z } from 'zod';
import { crearApp, manejarErrores, HttpError } from '../../common/http.js';
import { db, datos } from '../../common/supabase.js';
import { requiereAuth, requiereInterno } from '../../common/auth.js';
import { validar } from '../../common/validate.js';

const app = crearApp('alerts-service');

// Para no repetir la misma alerta en cada lectura.
const MINUTOS_ENTRE_ALERTAS = 5;

const nuevaSchema = z.object({
  user_id: z.string().uuid(),
  device_id: z.string().uuid(),
  tipo: z.string().max(40),
  mensaje: z.string().max(200),
  valor: z.number().optional(),
});
const listaSchema = z.object({
  deviceId: z.string().uuid().optional(),
  leida: z.enum(['true', 'false']).optional(),
  limit: z.coerce.number().int().min(1).max(100).default(50),
});

// RF08: la crea telemetry-service cuando se cumple la condición
app.post('/internal/alertas', requiereInterno, async (req, res) => {
  const alerta = validar(nuevaSchema, req.body);
  const desde = new Date(Date.now() - MINUTOS_ENTRE_ALERTAS * 60_000).toISOString();
  const reciente = datos(
    await db.from('alertas').select('id').eq('device_id', alerta.device_id).eq('tipo', alerta.tipo)
      .gte('created_at', desde).limit(1),
  );
  if (reciente.length) return res.json({ creada: false });
  datos(await db.from('alertas').insert(alerta));
  res.status(201).json({ creada: true });
});

app.use('/alertas', requiereAuth);

// Funcionalidad adicional: notificaciones. La app consulta ?leida=false y notifica.
app.get('/alertas', async (req, res) => {
  const { deviceId, leida, limit } = validar(listaSchema, req.query);
  let q = db.from('alertas').select().eq('user_id', req.user.id)
    .order('created_at', { ascending: false }).limit(limit);
  if (deviceId) q = q.eq('device_id', deviceId);
  if (leida) q = q.eq('leida', leida === 'true');
  res.json(datos(await q));
});

app.patch('/alertas/:id/leida', async (req, res) => {
  const id = validar(z.coerce.number().int().positive(), req.params.id);
  const filas = datos(
    await db.from('alertas').update({ leida: true }).eq('id', id).eq('user_id', req.user.id).select(),
  );
  if (!filas.length) throw new HttpError(404, 'Alerta no encontrada');
  res.json(filas[0]);
});

manejarErrores(app);
const puerto = process.env.ALERTS_PORT || 3004;
app.listen(puerto, () => console.log(`alerts-service en :${puerto}`));
