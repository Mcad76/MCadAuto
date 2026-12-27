# MCadAuto

**Launcher de coche estilo Android Auto / Tesla** creado por **MCad**.

- Paquete: `com.mcad.mcadauto`
- Repositorio: `MCad/MCadAuto` (GitHub)
- Min Android: 8.0 (API 26) · Target: 35

## Interfaces
- **Android Auto**: tarjetas grandes, navegación/música/teléfono, oscuro y legible.
- **Tesla**: estilo minimalista premium, paneles oscuros, acento rojo/blanco.
- **Personalizable**: foto propia + color de acento + opacidad/paneles.
- También incluye estilos clásicos (montaña, ciudad, taller, femenino, cartoon).

Todas las interfaces son editables (widgets, colores, foto, apps favoritas, escala).

## ZLink integrado
- Detección automática de conexión Bluetooth del coche.
- Al detectar el dispositivo configurado (o cualquier dispositivo de coche), lanza ZLink automáticamente.
- Botón manual ZLink y comando de voz: "abre zlink / conectar coche / android auto".
- Configurable: activar/desactivar auto-lanzado, elegir app destino (ZLink/ZLink5/Android Auto), elegir dispositivo BT disparador.

## Funciones
- 3 escritorios con widgets libres (velocímetro GPS/OBD, música, navegación, clima, OBD2, brújula, accesos, voz, etc.).
- Asistente de voz offline (Vosk español) + TTS + comandos personalizados.
- Música local/USB y control de sesiones multimedia externas.
- Mapa offline MBTiles + avisos GeoJSON por proximidad.
- OBD2 ELM327 Bluetooth + monitor CANBUS pasivo (XY-AUTO/Hiworld).
- Burbuja flotante de voz.
- Arranque en boot opcional (burbuja).

## Compilación
```bash
./gradlew assembleDebug
```

## Nota
ZLink es una app de terceros; MCadAuto la detecta y la lanza, no la incluye. La auto-conexión depende de los permisos Bluetooth y del comportamiento del firmware de la radio.
