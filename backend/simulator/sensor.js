// Simula el ESP32: node --env-file=.env simulator/sensor.js <deviceId>
import mqtt from 'mqtt';

const deviceId = process.argv[2];
if (!deviceId) {
  console.error('Uso: npm run simulador -- <deviceId>');
  process.exit(1);
}

let humedad = 60;
let bomba = false;

const client = mqtt.connect(process.env.MQTT_URL, {
  will: { topic: `riego/${deviceId}/status`, payload: 'offline', retain: true, qos: 1 },
});

client.on('connect', () => {
  console.log('Simulador conectado');
  client.publish(`riego/${deviceId}/status`, 'online', { retain: true, qos: 1 });
  client.subscribe(`riego/${deviceId}/cmd`);
});

client.on('message', (_topic, payload) => {
  bomba = payload.toString() === 'ON';
  console.log('Comando recibido: bomba', bomba ? 'ON' : 'OFF');
});

// El suelo se seca solo; con la bomba encendida se humedece.
setInterval(() => {
  humedad += bomba ? 4 : -2;
  humedad = Math.min(100, Math.max(0, humedad + (Math.random() - 0.5)));
  const lectura = { humedad: Number(humedad.toFixed(1)), bomba };
  client.publish(`riego/${deviceId}/humedad`, JSON.stringify(lectura), { qos: 1 });
  console.log('Publicado', lectura);
}, 3000);

process.on('SIGINT', () => {
  client.publish(`riego/${deviceId}/status`, 'offline', { retain: true }, () => process.exit());
});
