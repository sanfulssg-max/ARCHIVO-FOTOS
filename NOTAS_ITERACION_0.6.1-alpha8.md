# Iteración 0.6.1-alpha8 — consulta y filtros locales

## Cambios
- Se añade una consulta del catálogo con filtro por año (`AAAA`) o mes (`AAAA-MM`) usando la fecha EXIF guardada.
- Se añade búsqueda textual por ciudad/provincia cuando esos campos estén poblados y, mientras se completa la geocodificación, por nombre de carpeta SAF.
- Los resultados muestran nombre, fecha EXIF, GPS, campos de ubicación y carpeta. La consulta está limitada a 500 filas para evitar diálogos excesivamente grandes en móviles.
- El diagnóstico GPS muestra ahora autoridad del proveedor y URI documental, dato necesario para identificar cómo Samsung entrega los archivos al lector EXIF.
- No se modifica el esquema Room; no requiere migración de base de datos.
- Se incrementa `versionCode` a 67 y `versionName` a `0.6.1-alpha8-catalog-filter`.

## Límites conocidos
- No es todavía una galería visual con miniaturas; los resultados son una lista de texto.
- Ciudad/provincia siguen sin geocodificación automática; la búsqueda puede usar esos campos cuando estén asignados o la carpeta de origen.
- El código se ha revisado estáticamente en esta entrega. No hay Gradle/Android SDK instalado en el entorno de trabajo, por lo que no se declara compilación ni prueba en dispositivo.
- La lectura GPS requiere confirmar en la tablet Samsung la autoridad URI que aparece en «Ver diagnóstico GPS».

## Privacidad y originales
- La base de datos y los metadatos permanecen en almacenamiento privado de la app.
- El selector SAF conserva acceso de solo lectura. No se mueven, renombran, copian ni borran las fotografías originales.
- No se añade permiso INTERNET ni envío a servicios externos.
