# Iteración 0.6.1-alpha6 — consulta de duplicados

## Cambios
- Se conecta la consulta Room `observeDuplicates()` a una pantalla sencilla accesible desde la actividad principal.
- El listado muestra nombre, carpeta relativa, tamaño y el ID del primer registro idéntico. Se limita la presentación a 100 filas para no bloquear la interfaz con catálogos grandes.
- Se actualiza la versión visible a alpha6 y `versionCode` a 65.
- Se corrige el mensaje final de importación: los omitidos son documentos cuyo mismo URI ya estaba catalogado; los archivos idénticos en otros URI se conservan y se contabilizan como nuevos.
- README actualizado para que no contradiga el funcionamiento SHA-256 de alpha5.

## Comprobaciones realizadas
- Revisión estática automatizada de ocho invariantes: recorrido SAF, lectura sin operaciones destructivas, SHA-256, EXIF fecha/GPS, relación de duplicados, acceso desde UI, migraciones no destructivas y ausencia de permiso INTERNET. Las ocho comprobaciones pasan.
- El proyecto sigue sin compilarse aquí: no hay Gradle ni Android SDK disponibles en el entorno. No se afirma que exista un APK ni que se haya probado en Samsung.
- No se han utilizado fotografías personales ni servicios externos.

## Pendiente
- Compilación Android real y prueba en tablet.
- Gestión de permisos/reanudación robusta tras reinicio y control de importación en curso.
- Galería, filtros por fecha/ubicación, informe de localizaciones únicas y geocodificación local.
