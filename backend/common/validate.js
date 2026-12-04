import { HttpError } from './http.js';

export function validar(schema, entrada) {
  const r = schema.safeParse(entrada);
  if (!r.success) {
    const detalle = r.error.issues.map((i) => `${i.path.join('.')}: ${i.message}`).join('; ');
    throw new HttpError(400, `Datos inválidos (${detalle})`);
  }
  return r.data;
}
