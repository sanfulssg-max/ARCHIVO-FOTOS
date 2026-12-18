# Iteración 0.6.1-alpha7 — acceso a GPS EXIF original

## Cambios
- Se declara `ACCESS_MEDIA_LOCATION` en el manifiesto.
- Al seleccionar una carpeta, la actividad solicita el permiso de ubicación de metadatos EXIF en Android 10 o superior. Si el usuario lo deniega, la importación continúa, avisando de que Android podría ocultar el GPS.
- La lectura EXIF detecta URIs de MediaStore y documentos de imágenes de MediaProvider; para estos convierte el identificador de documento a un URI de MediaStore y usa `MediaStore.setRequireOriginal()` antes de abrir el flujo.
- Se mantiene el acceso SAF de solo lectura y no se modifica, mueve ni borra ningún original.
- Al volver a importar una carpeta, se vuelven a leer las etiquetas EXIF de documentos ya catalogados y se actualizan los metadatos cuando se encuentran valores nuevos; así no es necesario borrar el catálogo para reparar registros anteriores.
- Se incrementa `versionCode` a 66 y versión a `0.6.1-alpha7-exif-location`.

## Límite conocido
- Si el proveedor SAF devuelve una URI de otro proveedor que ya entrega una copia con GPS oculto, la conversión a MediaStore no se aplica automáticamente. La prueba en el Samsung debe confirmar el proveedor/URI real.
- `ACCESS_MEDIA_LOCATION` permite pedir metadatos originales de MediaStore; no es el permiso para conocer la ubicación actual del teléfono.

## Prueba necesaria
1. Instalar la nueva APK.
2. Seleccionar de nuevo la carpeta de fotos y aceptar el permiso de ubicación de metadatos.
3. Volver a seleccionar la misma carpeta para que se actualicen también los registros ya catalogados.
4. Abrir el diagnóstico GPS y comprobar que las referencias N/S y E/O y las coordenadas ya no son 0/1.
