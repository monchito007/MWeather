# Hoja de ruta de MWeather

Propuestas de mejora pendientes. Última revisión: 28/12/2026.

## Funcionalidades nuevas

- [x] **Ciudades favoritas**: guardar varias ciudades y pasar de una a otra deslizando. Se guardan con DataStore (como JSON), sin Room: son pocas ciudades y no hacía falta una base de datos. El tiempo de las favoritas no sustituye a la caché offline ni al widget.
- [x] **Caché offline**: guardar el último pronóstico y mostrarlo sin conexión, con un indicador de "actualizado hace X min". Guardado como JSON en `files/last_forecast.json`.
- [x] **Widget** para la pantalla de inicio (Jetpack Glance). Usa la caché, así que funciona sin conexión.
- [x] **Calidad del aire y polen** con la [API de Air Quality de Open-Meteo](https://open-meteo.com/en/docs/air-quality-api) (gratuita). Índice europeo, PM2.5, PM10, NO₂ y O₃; el polen solo aparece en Europa y en temporada.
- [x] **Alertas de lluvia** mediante notificaciones (WorkManager). Se activan en Ajustes; cada hora se mira la última ciudad principal mostrada y se avisa si se espera lluvia en las próximas 3 h, como mucho una vez cada 6 h por ciudad. No usa la ubicación en segundo plano.
- [x] **Cielo vivo**: el fondo y sus dibujos cambian con el tiempo y la hora (día, amanecer/atardecer y noche), con versiones más apagadas en modo oscuro. Los colores de cada cielo están en `ui/weather/sky` y una prueba comprueba que el texto se lee en todos.
- [x] **Gráfico por horas**: curva de temperatura con barras de lluvia debajo, y botones para ver lluvia o viento. Cada hora muestra su día; al tocarla se ven debajo su temperatura, lluvia, viento y humedad.
- [x] **Métricas visuales**: brújula del viento que gira con el móvil (sensor de rotación, sin permisos; sin sensor, el norte queda arriba), recorrido del sol entre amanecer y atardecer, y escala de color para el UV.
- [x] **Animar el cielo vivo**: todos los cielos tienen movimiento lento (nubes, niebla, lluvia, nieve, granizo, rayo, luz del sol y de la luna, estrellas). Se queda quieto si Android tiene quitadas las animaciones y fuera de la pantalla; con el ahorro de batería se sigue moviendo. El modo divertido no muestra estos dibujos.
- [x] **Cielo realista**: los dibujos se sustituyen por un cielo a pantalla completa generado por la GPU (OpenGL ES 2, `res/raw/sky_fragment.glsl`): nubes con volumen, sol, luna, estrellas, lluvia con gotas en el cristal, nieve, granizo, niebla, escarcha y rayos espaciados que no parpadean. Baja el detalle solo si el móvil va lento, y si no puede mostrarlo deja el degradado. El texto pasa a ser blanco en todos los cielos.
- [ ] **Diseño para tablet y plegables**. Requiere volver a añadir Material3 Adaptive (se eliminó por no usarse).
- [x] **Flecha de dirección del viento en todas las indicaciones de viento**: en la tarjeta principal, en cada hora (`wind_direction_10m` por hora) y en la tarjeta "Viento". Componente compartido `WindArrow`/`WindCompass`. El pronóstico diario no muestra viento, así que ahí no hace falta; si algún día se añade, usar `wind_direction_10m_dominant`.

- [x] **Widget con cielos realistas**: una foto fija del cielo de la app y sus iconos en lugar de emojis. Según el tamaño muestra lo básico, las próximas horas o también los próximos días.

## Mejoras técnicas

- [x] **Límite de espera de la ubicación**: si el móvil no consigue ubicación en 8 s, la app deja de esperar y carga la ciudad por defecto (antes podía tardar unos 30 s).
- [ ] **Mover `TemperatureUnit`, `AppLanguage` y `ThemeMode` a `domain`**. Ahora están en `ui.weather` y la capa de datos (`data/preferences`) los importa desde la interfaz.
- [x] **Idioma del sistema en el primer arranque**: si no hay idioma guardado, la app usa el primero de los idiomas del móvil que tenga (español o inglés), o inglés si no tiene ninguno. Vale también para el widget y las alertas de lluvia.
- [ ] **Medir el rendimiento de `ColorfulWeatherIcon`**. Cada redibujado vuelve a crear los `Path` y `Brush`. Si se confirma que es un problema, valorar `drawWithCache`; no se aplicó porque añade complejidad sin una mejora medida.
- [ ] **Test de extremo a extremo** que arranque la app completa. Habría que simular la red y el permiso de ubicación para que no falle de forma intermitente.

### Descartado por ahora

- **Subir `minSdk` a 26 o activar `coreLibraryDesugaring`**. Las fechas ya usan `Calendar` y funcionan desde Android 7 (API 24); subir el mínimo dejaría fuera esos dispositivos sin ganar nada concreto.

## Hecho

Mejoras de la revisión inicial, ya en `main`:

- Errores de red visibles en lugar de datos inventados
- Geocodificación inversa fuera del hilo principal
- Una sola carga al arrancar (también al rotar la pantalla)
- Logging HTTP solo en builds de depuración
- Preferencias y última ciudad guardadas con DataStore
- Textos en `strings.xml` (inglés y español) con selector de idioma en la app
- Dependencias sin usar eliminadas y versiones fijas
- Moshi con adaptadores generados, sin reflexión
- "—" para los datos que faltan en lugar de ceros
- Contenedor de dependencias manual (`di/AppContainer`)
- Tests de interfaz con Compose y limpieza de los iconos del tiempo

Resultado: el APK de release pasó de 4,9 MB a 3 MB.
