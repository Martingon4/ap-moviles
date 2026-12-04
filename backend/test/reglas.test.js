import test from 'node:test';
import assert from 'node:assert/strict';
import { evaluarRiego } from '../services/telemetry/reglas.js';

const base = { umbral: 30, riegoAuto: true, bomba: false };

test('humedad baja con riego automático: alerta y enciende bomba', () => {
  assert.deepEqual(evaluarRiego({ ...base, humedad: 20 }), { alerta: 'HUMEDAD_BAJA', bomba: 'ON' });
});

test('humedad baja sin riego automático: solo alerta', () => {
  assert.deepEqual(evaluarRiego({ ...base, riegoAuto: false, humedad: 20 }), { alerta: 'HUMEDAD_BAJA', bomba: null });
});

test('humedad baja con bomba ya encendida: no repite el comando', () => {
  assert.deepEqual(evaluarRiego({ ...base, bomba: true, humedad: 25 }), { alerta: 'HUMEDAD_BAJA', bomba: null });
});

test('bomba encendida y humedad entre umbral y umbral+10: sigue encendida', () => {
  assert.deepEqual(evaluarRiego({ ...base, bomba: true, humedad: 35 }), { alerta: null, bomba: null });
});

test('bomba encendida y humedad >= umbral+10: se apaga', () => {
  assert.deepEqual(evaluarRiego({ ...base, bomba: true, humedad: 40 }), { alerta: null, bomba: 'OFF' });
});

test('humedad normal con bomba apagada: nada', () => {
  assert.deepEqual(evaluarRiego({ ...base, humedad: 50 }), { alerta: null, bomba: null });
});
