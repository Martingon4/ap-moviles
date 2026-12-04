import { createClient } from '@supabase/supabase-js';
import { HttpError } from './http.js';

export const db = createClient(process.env.SUPABASE_URL, process.env.SUPABASE_SERVICE_KEY, {
  auth: { persistSession: false },
});

// Lanza error si Supabase falla; si no, devuelve los datos.
export function datos({ data, error }) {
  if (error) {
    const e = new HttpError(error.code === '23505' ? 409 : 500, error.message);
    e.code = error.code;
    throw e;
  }
  return data;
}
