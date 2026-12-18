# Iteración 0.6.1-alpha4 — duplicados por contenido

## Cambios
- Añadido SHA-256 opcional por fotografía, calculado leyendo el flujo SAF en bloques de 64 KiB. No se copia, mueve, renombra ni modifica el original.
- Antes de extraer EXIF e insertar una fotografía nueva, se consulta si ese SHA-256 ya existe. Se evita catalogar el mismo contenido con otra URI/carpeta.
- La URI sigue siendo la clave de repetición primaria. Si Android no permite leer el flujo para calcular el hash, la importación continúa con deduplicación por URI.
- Room pasa de esquema 3 a 4 mediante migración no destructiva; se elimina la migración destructiva automática para no borrar un catálogo existente al actualizar.

## Comprobaciones de esta entrega
- Revisados los cambios de Kotlin, el índice Room, la migración 3→4 y la configuración del workflow de compilación.
- No se dispone de Gradle ni del Android SDK en este entorno; por tanto, no se afirma compilación ni prueba en dispositivo.

## Límites conocidos
- Las fotografías ya catalogadas antes de esta versión tienen `sha256 = NULL`; se calculará el hash cuando se vuelvan a incorporar mediante otra URI, pero no se recorre automáticamente el catálogo antiguo.
- El hash completo añade una lectura secuencial del archivo durante la primera importación. Para colecciones grandes puede aumentar el tiempo y consumo de batería.
- No se ha generado ni probado un APK en este entorno. La compilación prevista sigue siendo mediante el workflow de GitHub Actions con Gradle instalado en el runner.

## Privacidad
- No se transmiten imágenes ni hashes a servicios externos por el código de importación. SHA-256 se guarda solo en la base de datos privada Room.
