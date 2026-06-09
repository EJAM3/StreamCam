# StreamCam - App de Streaming de Video para Android

## Requisitos
- Android Studio (Hedgehog 2023.1.1 o superior)
- JDK 17
- Dispositivo Android 5.0+ (API 21) o emulador con cámara

## Cómo abrir y compilar

1. Abre **Android Studio**
2. Selecciona **File > Open**
3. Navega hasta la carpeta `StreamCam` y selecciónala
4. Espera que Gradle sincronice (necesita Internet para descargar dependencias)
5. Conecta tu teléfono Android con **USB Debugging** activado
6. Presiona **Run** (botón verde ▶)

## Cómo usar la app

1. Acepta los permisos de cámara y micrófono
2. Verás la vista previa de la cámara
3. Ingresa la URL de tu servidor de streaming:
   - **YouTube Live**: `rtmp://a.rtmp.youtube.com/live2/` + tu stream key
   - **Twitch**: `rtmp://live.twitch.tv/app/` + tu stream key
   - **Servidor propio**: `rtmp://TU_IP:1935/live/stream`
4. Presiona **Iniciar Stream**

## Características
- Streaming RTMP en HD (720p, 30fps, 4Mbps)
- Cambio de cámara frontal/trasera
- Flash on/off
- Indicador de estado y bitrate en tiempo real
- Reintentos automáticos en caso de desconexión
- Servicio en segundo plano con notificación persistente

## Para streaming local (red WiFi)
Puedes usar **nginx con módulo rtmp** en tu PC:
```
rtmp://192.168.1.X:1935/live/test
```
Y ver el stream con VLC apuntando a esa URL.

## Tecnologías usadas
- Kotlin
- RootEncoder (Pedro García) - RTMP/RTSP
- CameraX
- Android Foreground Service
