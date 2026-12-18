# Mi Archivo Fotográfico Android — 0.6.1-alpha

Continuación nativa Kotlin del proyecto. El prototipo web queda aparcado y se conserva únicamente como referencia histórica.

## Avance de esta iteración
- Se mantiene la importación recursiva mediante selector SAF y lectura de solo lectura.
- Se añade un historial local de las últimas importaciones (`import_runs`) con fecha de inicio/fin, estado y contadores.
- El resumen de importación distingue revisadas, nuevas, ya catalogadas, con/sin fecha EXIF, con/sin GPS y errores de lectura EXIF.
- La fecha se obtiene por prioridad de `DateTimeOriginal`, `DateTimeDigitized` y `DateTime`.
- Se amplía la lista de extensiones de fotografía/RAW reconocidas. Esto permite catalogar documentos, pero no garantiza decodificación o miniatura de todos los RAW/HEIC.
- Los originales no se copian, renombran, mueven ni borran.
- Nota histórica: las primeras alphas usaban migración destructiva; desde alpha4 se incorporan migraciones no destructivas 3→4 y, en alpha5, 4→5.

## Límites conocidos
- La compilación de la iteración alpha7 consta como `BUILD SUCCESSFUL` en el registro aportado el 17-12-2026; el APK se instaló y abrió en otro dispositivo Android según la prueba comunicada por el usuario. No consta todavía una prueba completa en la tablet Samsung.
- La iteración alpha8 de este paquete solo ha pasado verificaciones estáticas y pruebas aisladas de la consulta SQL; no se ha compilado con Gradle/Android SDK en este entorno.
- El SHA-256 se calcula en la importación; los duplicados exactos se conservan como filas independientes y se relacionan con el primer registro. La URI evita volver a insertar el mismo documento.
- Todavía no hay galería visual, filtros funcionales, selección por fecha/ubicación, edición de personas/álbumes/favoritos, exportación/restauración ni geocodificación país/provincia/ciudad.
- El informe solicitado de localizaciones únicas por fecha (país/provincia/ciudad) sigue pendiente de geocodificación y de su pantalla/exportación. En esta iteración queda preparada la trazabilidad de importación y la medición de cobertura EXIF/GPS.

## Privacidad
- No se declara permiso INTERNET.
- Las fotos se leen con permiso persistente SAF; solo se guarda metadata en Room.
- No se envían fotografías a servicios externos.

## Requisitos de compilación
Android Gradle Plugin 8.7.3, Kotlin 2.0.21, JDK 17 y Android SDK 35. No se ha configurado una compilación desde la propia tablet; Android Studio no es una aplicación Android instalable convencional.

## Compilación sin ordenador propio
Se añade un flujo manual de GitHub Actions para compilar el APK en un runner Linux alojado por GitHub. Requiere que el proyecto se suba a un repositorio GitHub (recomendable privado) y que el usuario inicie `Build Android APK` desde la pestaña Actions; el resultado se descarga como artefacto. El flujo sube solo código fuente y archivos de compilación: nunca se deben añadir fotografías personales ni respaldos del catálogo. La compilación remota alpha7 sí se ejecutó correctamente según el registro guardado; la compilación alpha8 requiere subir estos cambios al repositorio y lanzar de nuevo el flujo manual. Referencias de configuración: documentación oficial de [Gradle Actions](https://docs.gradle.org/current/userguide/github-actions.html) y [Android SDK setup action](https://github.com/android-actions/setup-android).

## Diagnóstico GPS 0.6.1-alpha2
Se conserva ahora el texto de las etiquetas GPS originales (latitud/longitud y referencias N/S/E/W), además de fecha GPS y método de posicionamiento cuando están presentes. La pantalla principal incluye **Ver diagnóstico GPS (últimas 30)**. Esto permite contrastar la lectura SAF/ExifInterface con ExifTool y detectar si el problema está en el acceso al documento o en la interpretación de EXIF. Véase `NOTAS_DIAGNOSTICO_GPS_0.6.1-alpha2.md`.


## Iteración alpha3 (12-12-2026)

El diagnóstico GPS ahora incluye también las últimas fotografías sin coordenadas interpretadas, mostrando etiquetas EXIF originales y fecha de captura. Se añadió manejo visible del fallo al persistir el permiso SAF. Detalles y límites en `NOTAS_ITERACION_0.6.1-alpha3.md`. Esta iteración está revisada estáticamente; no se ha compilado ni probado en una tablet.


## Iteración 0.6.1-alpha4

La importación calcula SHA-256 y conserva cada archivo físico; en alpha5 las copias idénticas se relacionan sin descartarse. Migraciones Room 3→4 y 4→5 no destructivas. Consulta `NOTAS_ITERACION_0.6.1-alpha4.md`.


## Iteración 0.6.1-alpha5

Los duplicados exactos por SHA-256 ya no se descartan: cada archivo físico se conserva como entrada independiente y las copias posteriores quedan relacionadas con la primera. Se añade migración Room 4→5 y consultas DAO para listar/contar duplicados. La interfaz de gestión sigue pendiente. Ver `NOTAS_ITERACION_0.6.1-alpha5.md`.


## Iteración 0.6.1-alpha6

- Se añade una pantalla sencilla para consultar las copias duplicadas detectadas por SHA-256 (nombre, carpeta, tamaño y referencia al registro original).
- Se corrige el texto de estado para distinguir documentos ya catalogados por URI de copias idénticas en otras ubicaciones.
- Se actualiza la versión visible y el versionCode.
- Revisión estática únicamente: no se ha compilado ni ejecutado en Android.


## Iteración 0.6.1-alpha6

Se incorpora una pantalla para consultar copias exactas detectadas por SHA-256 (máximo 100 filas por consulta visual), y se aclara el contador de documentos ya catalogados por URI. Revisión estática automatizada: 8/8 invariantes comprobados. Sin compilación ni prueba en dispositivo en esta iteración. Ver `NOTAS_ITERACION_0.6.1-alpha6.md`.


## Iteración alpha7
Se incorpora solicitud de `ACCESS_MEDIA_LOCATION` y lectura del original mediante `MediaStore.setRequireOriginal()` cuando el documento SAF procede de MediaProvider. Véase `NOTAS_ITERACION_0.6.1-alpha7.md`.


## Iteración alpha8
Se incorpora consulta local con filtro por año/mes EXIF y búsqueda por ciudad/provincia asignada o carpeta SAF. El diagnóstico GPS muestra autoridad y URI para identificar el proveedor documental de Samsung. Los resultados se limitan a 500 registros y aún no incluyen miniaturas ni geocodificación automática. Ver `NOTAS_ITERACION_0.6.1-alpha8.md`.
