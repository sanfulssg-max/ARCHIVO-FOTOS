# Diagnóstico GPS — 0.6.1-alpha2

## Cambio de esta iteración
- Se conserva en la base de datos el texto original leído por Android para `GPSLatitude`, `GPSLatitudeRef`, `GPSLongitude` y `GPSLongitudeRef`.
- Se guardan también `GPSDateStamp` y `GPSProcessingMethod` cuando existen.
- Se añade en la pantalla principal el botón **Ver diagnóstico GPS (últimas 30)** para consultar las etiquetas originales y las coordenadas decimales catalogadas.
- Se valida el rango geográfico de latitud (-90..90) y longitud (-180..180).
- Un par `0,0` no se descarta automáticamente: es una coordenada geográfica válida. La ausencia de GPS se determina por la lectura EXIF, no por comprobar si los números son cero.

## Qué permite comprobar
La app ya no se limita a indicar “con GPS/sin GPS”: permite inspeccionar qué etiquetas GPS consiguió leer Android desde el URI SAF seleccionado. Esto aporta evidencia para contrastar con ExifTool ejecutado sobre el mismo JPG.

## Limitaciones
- Esta compilación aún no se ha ejecutado en un dispositivo Samsung.
- No se ha compilado el APK en este entorno; el código requiere una ejecución real de Gradle/Android SDK.
- La lectura actual usa `ExifInterface.getLatLong()` para el valor decimal y conserva en paralelo las etiquetas originales. La precisión decimal está limitada por la API que devuelve `FloatArray`.
- El catálogo alpha sigue usando migración destructiva para cambios de esquema: borrar el catálogo de pruebas antes de instalar una versión con esquema distinto. No usar con un catálogo que se quiera conservar.

## Prueba propuesta
1. Elegir una carpeta pequeña con 3-10 JPG Samsung ya comprobados con ExifTool.
2. Importarla mediante el selector de carpetas Android.
3. Abrir **Ver diagnóstico GPS** y comparar las etiquetas raw y coordenadas con ExifTool para exactamente los mismos archivos.
4. Registrar por separado: GPS correcto, etiquetas ausentes, etiquetas presentes pero no interpretables, y errores de lectura.

No se envían imágenes ni metadatos a ningún servicio externo. No se ha añadido permiso INTERNET.
