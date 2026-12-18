# Iteración 0.6.1-alpha3 — diagnóstico GPS y permisos SAF

## Cambios realizados
- El informe de diagnóstico ahora consulta las últimas 30 fotografías importadas, no solamente las que ya tienen GPS. Esto evita ocultar precisamente las imágenes cuyo GPS no pudo leerse.
- Cada muestra informa de la fecha EXIF, coordenadas decimales (o `NO INTERPRETADO`) y las etiquetas GPS originales/refencias almacenadas.
- La concesión de permiso persistente SAF queda protegida frente a `SecurityException`, con mensaje visible para volver a seleccionar la carpeta.
- Se mantiene el acceso de solo lectura: no se copian, renombran, mueven ni borran originales.

## Decisiones
- Mantener la lectura mediante `ContentResolver.openInputStream(uri)` + AndroidX `ExifInterface`, que inspecciona el flujo del documento SAF. No se convierte la foto a bitmap antes de leer EXIF.
- El diagnóstico se limita a las 30 últimas importaciones por fecha de alta para que el cuadro sea manejable en móvil/tablet.

## Limitaciones conocidas
- La detección de duplicados todavía se basa en URI documental. Dos copias idénticas con URI distintos pueden entrar como registros separados.
- La importación recorre árboles SAF con `DocumentFile.listFiles()`; el rendimiento con miles de archivos y proveedores concretos debe medirse en la tablet Samsung.
- No se ha verificado compilación, instalación ni lectura real en dispositivo en este entorno. No se entrega APK.
