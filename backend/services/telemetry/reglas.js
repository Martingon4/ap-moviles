// Regla de riego automático. Función pura para poder probarla sin MQTT ni base de datos.
// Histéresis: la bomba se apaga cuando la humedad supera el umbral + HISTERESIS,
// así no se enciende y apaga en cada lectura.
export const HISTERESIS = 10;

export function evaluarRiego({ humedad, umbral, riegoAuto, bomba }) {
  const resultado = { alerta: null, bomba: null };
  if (humedad < umbral) {
    resultado.alerta = 'HUMEDAD_BAJA';
    if (riegoAuto && !bomba) resultado.bomba = 'ON';
  } else if (riegoAuto && bomba && humedad >= umbral + HISTERESIS) {
    resultado.bomba = 'OFF';
  }
  return resultado;
}
