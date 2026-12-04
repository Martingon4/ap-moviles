import express from 'express';
import cors from 'cors';
import helmet from 'helmet';
import { rateLimit } from 'express-rate-limit';
import { createProxyMiddleware } from 'http-proxy-middleware';

// Único punto de entrada para la app Android. Las rutas /internal nunca se exponen aquí.
const app = express();
app.use(helmet());
app.use(cors());
app.use(rateLimit({ windowMs: 60_000, limit: 300 }));
// Límite estricto en login/registro contra fuerza bruta
app.use('/api/auth', rateLimit({ windowMs: 15 * 60_000, limit: 50 }));

const rutas = [
  ['/api/auth', process.env.AUTH_URL, '/auth'],
  ['/api/devices', process.env.DEVICES_URL, '/devices'],
  ['/api/mediciones', process.env.TELEMETRY_URL, '/mediciones'],
  ['/api/alertas', process.env.ALERTS_URL, '/alertas'],
];

for (const [prefijo, target, destino] of rutas) {
  app.use(
    createProxyMiddleware({
      pathFilter: prefijo,
      target,
      changeOrigin: true,
      pathRewrite: { [`^${prefijo}`]: destino },
      on: {
        error: (_err, _req, res) => {
          res.writeHead(503, { 'content-type': 'application/json' });
          res.end(JSON.stringify({ error: 'Servicio no disponible' }));
        },
      },
    }),
  );
}

app.get('/health', (_req, res) => res.json({ servicio: 'gateway', ok: true }));
app.use((_req, res) => res.status(404).json({ error: 'Ruta no encontrada' }));

const puerto = process.env.GATEWAY_PORT || 3000;
app.listen(puerto, () => console.log(`gateway en :${puerto}`));
