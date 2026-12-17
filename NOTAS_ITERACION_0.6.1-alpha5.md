# Iteración 0.6.1-alpha5 — conservar duplicados como elementos catalogados

## Cambio principal
La deduplicación SHA-256 de alpha4 omitía por completo el segundo archivo idéntico. Eso podía ocultar que existían copias en carpetas distintas. En alpha5 se conserva cada archivo físico como registro independiente y se marca la copia posterior mediante `duplicateOfPhotoId`, enlazándola con el primer registro con el mismo SHA-256.

- El URI sigue siendo único: una segunda pasada sobre el mismo documento no crea otra fila.
- SHA-256 pasa a ser índice no único para agrupar copias idénticas.
- Los archivos idénticos en URIs distintas permanecen visibles en el catálogo y conservan su ruta, nombre y metadatos EXIF propios.
- Se añade consulta DAO para observar copias duplicadas y contar registros marcados.
- Migración Room 4→5 no destructiva; se conserva también la migración 3→4 de alpha4.
- No se modifica ningún original ni se transmiten fotos fuera del dispositivo.

## Verificación y límites
Revisión estática de los cambios y del encadenamiento de migraciones. No se ha ejecutado Gradle porque este entorno no tiene el comando `gradle` instalado; tampoco se ha generado ni probado un APK. La pantalla de gestión de duplicados todavía está pendiente de conectar a la consulta DAO.
