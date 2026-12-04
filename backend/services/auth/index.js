import bcrypt from 'bcryptjs';
import { z } from 'zod';
import { crearApp, manejarErrores, HttpError } from '../../common/http.js';
import { db, datos } from '../../common/supabase.js';
import { firmarToken, requiereAuth } from '../../common/auth.js';
import { validar } from '../../common/validate.js';

const app = crearApp('auth-service');

const correoSchema = z.string().trim().toLowerCase().email('Escribe un correo válido');
const registroSchema = z.object({
  nombre: z.string().trim().min(2).max(60),
  email: correoSchema,
  password: z.string()
    .regex(/\p{Lu}/u, 'Incluye una mayúscula')
    .regex(/\p{Nd}/u, 'Incluye un número')
    .regex(/[\p{P}\p{S}]/u, 'Incluye un carácter especial')
    .refine((valor) => !/[^\p{L}\p{N}\p{P}\p{S}]/u.test(valor), 'Usa letras, números y símbolos sin espacios')
    .refine((valor) => [...valor].length >= 6, 'Usa al menos 6 caracteres')
    .refine((valor) => Buffer.byteLength(valor, 'utf8') <= 72, 'La contraseña es demasiado larga (máximo 72 bytes)'),
});
const loginSchema = z.object({
  email: correoSchema,
  password: z.string().min(1),
});

const publico = (u) => ({ id: u.id, nombre: u.nombre, email: u.email });

// RF01: registro
app.post('/auth/register', async (req, res) => {
  const { nombre, email, password } = validar(registroSchema, req.body);
  const password_hash = await bcrypt.hash(password, 10);
  let usuario;
  try {
    usuario = datos(await db.from('usuarios').insert({ nombre, email, password_hash }).select().single());
  } catch (e) {
    if (e.status === 409) throw new HttpError(409, 'El correo ya está registrado');
    throw e;
  }
  res.status(201).json({ token: firmarToken(usuario), usuario: publico(usuario) });
});

// RF01: inicio de sesión
app.post('/auth/login', async (req, res) => {
  const { email, password } = validar(loginSchema, req.body);
  const usuario = datos(await db.from('usuarios').select().eq('email', email).maybeSingle());
  const valido = usuario && (await bcrypt.compare(password, usuario.password_hash));
  if (!valido) throw new HttpError(401, 'Correo o contraseña incorrectos');
  res.json({ token: firmarToken(usuario), usuario: publico(usuario) });
});

app.get('/auth/me', requiereAuth, async (req, res) => {
  const usuario = datos(await db.from('usuarios').select().eq('id', req.user.id).single());
  res.json(publico(usuario));
});

manejarErrores(app);
const puerto = process.env.AUTH_PORT || 3001;
app.listen(puerto, () => console.log(`auth-service en :${puerto}`));
