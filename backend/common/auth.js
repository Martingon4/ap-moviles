import jwt from 'jsonwebtoken';
import { HttpError } from './http.js';

export function firmarToken(usuario) {
  return jwt.sign({ id: usuario.id, email: usuario.email }, process.env.JWT_SECRET, { expiresIn: '8h' });
}

// Exige "Authorization: Bearer <token>" y deja el usuario en req.user.
export function requiereAuth(req, _res, next) {
  const token = (req.headers.authorization || '').replace(/^Bearer /, '');
  try {
    const { id, email } = jwt.verify(token, process.env.JWT_SECRET);
    req.user = { id, email };
    next();
  } catch {
    next(new HttpError(401, 'Token inválido o ausente'));
  }
}

// Para rutas /internal: solo otros microservicios con la clave compartida.
export function requiereInterno(req, _res, next) {
  if (req.headers['x-internal-key'] !== process.env.INTERNAL_KEY) {
    return next(new HttpError(403, 'Acceso interno denegado'));
  }
  next();
}
