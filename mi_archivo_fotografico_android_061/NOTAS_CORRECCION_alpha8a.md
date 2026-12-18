# Corrección alpha8a — dependencia SQLite explícita

## Motivo
La versión alpha8 utiliza `androidx.sqlite.db.SupportSQLiteDatabase` directamente en `AppDatabase.kt`, pero `app/build.gradle.kts` no declaraba de forma explícita el artefacto `androidx.sqlite:sqlite`.

## Cambio
Se añade `implementation("androidx.sqlite:sqlite:2.4.0")`, versión alineada con la línea de dependencias de Room 2.6.1.

## Verificación y límites
- Se ha comprobado que la dependencia queda declarada en `app/build.gradle.kts`.
- Se ha comprobado la presencia del import `androidx.sqlite.db.SupportSQLiteDatabase`.
- No se ha ejecutado Gradle ni una compilación Android en este entorno; por tanto, esta corrección aún debe validarse mediante GitHub Actions.
- Si el mensaje de error original menciona otra biblioteca o un fallo de descarga/repositorio, será necesario revisar el texto exacto del error.

No se modifica el código de importación ni se accede a fotografías personales.
