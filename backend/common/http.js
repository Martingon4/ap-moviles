import express from 'express';
import cors from 'cors';

export class HttpError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

// App Express base: JSON, /health y manejo de errores uniforme.
export function crearApp(nombre) {
  const app = express();
  app.use(cors());
  app.use(express.json({ limit: '100kb' }));
  app.get('/health', (_req, res) => res.json({ servicio: nombre, ok: true }));
  return app;
}

export function manejarErrores(app) {
  app.use((_req, res) => res.status(404).json({ error: 'Ruta no encontrada' }));
  app.use((err, _req, res, _next) => {
    const status = err.status || 500;
    if (status >= 500) console.error(err);
    res.status(status).json({ error: status >= 500 ? 'Error interno' : err.message });
  });
}

// Llamada HTTP entre microservicios, autenticada con INTERNAL_KEY.
export async function llamarServicio(url, method = 'GET', body) {
  let resp;
  try {
    resp = await fetch(url, {
      method,
      headers: { 'content-type': 'application/json', 'x-internal-key': process.env.INTERNAL_KEY },
      body: body ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new HttpError(503, 'Servicio no disponible');
  }
  const data = await resp.json().catch(() => ({}));
  if (!resp.ok) throw new HttpError(resp.status, data.error || 'Error en servicio interno');
  return data;
}

// Devuelve el dispositivo si pertenece al usuario; si no, 404.
export async function dispositivoDelUsuario(deviceId, userId) {
  const device = await llamarServicio(`${process.env.DEVICES_URL}/internal/devices/${deviceId}`);
  if (device.user_id !== userId) throw new HttpError(404, 'Dispositivo no encontrado');
  return device;
}
