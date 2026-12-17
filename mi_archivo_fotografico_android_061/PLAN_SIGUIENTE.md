# Hoja de ruta posterior a 0.6.0-alpha1

1. Compilar y resolver cualquier error de Gradle/Kotlin en un entorno Android SDK real.
2. Añadir exportación JSON/ZIP desde Room antes de importar colecciones importantes.
3. Diseñar e implementar importador del respaldo JSON web 0.5.6; validar conteos y referencias antes de confirmar la migración.
4. Añadir miniaturas locales en lotes, sin guardar originales duplicados.
5. Añadir filtros por fecha, ciudad/provincia/GPS, favoritos, álbumes y personas.
6. Mejorar identidad incremental: URI + tamaño + modificación y hash de contenido en segundo plano cuando sea necesario.
7. Añadir historial persistente de importaciones y recuperación de permisos revocados.
8. Incorporar base geográfica offline con atribución/licencia y, más adelante, agrupación facial local opt-in.

No cargar fotos personales a servicios externos en ninguna fase.
