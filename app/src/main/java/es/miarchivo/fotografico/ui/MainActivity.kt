package es.miarchivo.fotografico.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import es.miarchivo.fotografico.data.AppDatabase
import es.miarchivo.fotografico.importer.FolderImportWorker
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

class MainActivity : AppCompatActivity() {
    private lateinit var status: TextView
    private var pendingTreeUri: Uri? = null

    private val mediaLocationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val uri = pendingTreeUri
        pendingTreeUri = null
        if (uri != null) {
            if (granted) {
                startImport(uri)
            } else {
                status.text = "Permiso de ubicación EXIF denegado. Se importarán las fotos, pero Android puede ocultar sus coordenadas GPS. Puedes concederlo en Ajustes."
                startImport(uri)
            }
        }
    }
    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            try {
                // Persist read access so WorkManager can continue after the picker activity closes.
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                requestExifPermissionThenImport(uri)
            } catch (e: SecurityException) {
                status.text = "Android no ha concedido permiso persistente de lectura. Vuelve a seleccionar la carpeta."
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32, 48, 32, 32) }
        layout.addView(TextView(this).apply { text = "Mi Archivo Fotográfico"; textSize = 24f })
        layout.addView(TextView(this).apply {
            text = "Versión Android nativa 0.6.1-alpha8\n\nSelecciona una carpeta. La aplicación leerá sus fotografías y subcarpetas sin mover ni borrar los originales. El catálogo queda en el almacenamiento privado de esta aplicación."
            textSize = 16f; setPadding(0, 24, 0, 24)
        })
        layout.addView(Button(this).apply { text = "Seleccionar carpeta de fotografías"; setOnClickListener { picker.launch(null) } })
        layout.addView(Button(this).apply {
            text = "Consultar catálogo y filtrar"
            setOnClickListener { showCatalogFilter() }
        })
        layout.addView(Button(this).apply {
            text = "Ver fotografías duplicadas"
            setOnClickListener { showDuplicates() }
        })
        layout.addView(Button(this).apply {
            text = "Ver diagnóstico GPS (últimas 30)"
            setOnClickListener { showGpsDiagnostics() }
        })
        status = TextView(this).apply { textSize = 14f; setPadding(0, 24, 0, 0) }
        layout.addView(status)
        setContentView(layout)
        observeImport()
        lifecycleScope.launch {
            val dao = AppDatabase.get(this@MainActivity).photoDao()
            val count = dao.count()
            val duplicates = dao.duplicateCount()
            if (status.text.isNullOrBlank()) status.text = "Catálogo local: $count fotografías · $duplicates copias duplicadas."
        }
    }

    private fun showCatalogFilter() {
        val padding = (16 * resources.displayMetrics.density).toInt()
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding / 2, padding, 0)
        }
        val dateInput = EditText(this).apply {
            hint = "Año o mes (ej. 2024 o 2024-06)"
            singleLine = true
        }
        val locationInput = EditText(this).apply {
            hint = "Ciudad, provincia o nombre de carpeta"
            singleLine = true
        }
        form.addView(dateInput, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        form.addView(locationInput, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        android.app.AlertDialog.Builder(this)
            .setTitle("Filtrar catálogo local")
            .setMessage("La fecha usa la fecha EXIF. La búsqueda de ubicación coincide con ciudad/provincia asignadas o con la carpeta de origen.")
            .setView(form)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Buscar", null)
            .show().also { dialog ->
                dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                    val date = dateInput.text.toString().trim().ifBlank { null }
                    val location = locationInput.text.toString().trim().ifBlank { null }
                    if (date != null && !date.matches(Regex("\\d{4}(-\\d{2})?"))) {
                        dateInput.error = "Usa AAAA o AAAA-MM"
                        return@setOnClickListener
                    }
                    dialog.dismiss()
                    lifecycleScope.launch {
                        val rows = AppDatabase.get(this@MainActivity).photoDao().findFiltered(date, location)
                        val body = if (rows.isEmpty()) "No hay fotografías que coincidan." else rows.joinToString("\n\n") { photo ->
                            "${photo.displayName}\nFecha: ${photo.dateTaken ?: "sin fecha EXIF"}\n" +
                                "GPS: ${if (photo.latitude != null && photo.longitude != null) "${photo.latitude}, ${photo.longitude}" else "sin GPS"}\n" +
                                "Ubicación: ${listOfNotNull(photo.city, photo.province).joinToString(", ").ifBlank { "sin geocodificar" }}\n" +
                                "Carpeta: ${photo.relativePath.ifBlank { "/" }}"
                        }
                        android.app.AlertDialog.Builder(this@MainActivity)
                            .setTitle("Resultados (${rows.size}${if (rows.size == 500) "+" else ""})")
                            .setMessage(body)
                            .setPositiveButton("Cerrar", null)
                            .show()
                    }
                }
            }
    }

    private fun showDuplicates() {
        lifecycleScope.launch {
            val dao = AppDatabase.get(this@MainActivity).photoDao()
            val duplicates = dao.observeDuplicates().first()
            val message = if (duplicates.isEmpty()) "No hay copias idénticas detectadas por SHA-256." else
                duplicates.take(100).joinToString("\n\n") { photo ->
                    "${photo.displayName}\nCarpeta: ${photo.relativePath.ifBlank { "/" }}\nTamaño: ${photo.sizeBytes} bytes\nRegistro original: ${photo.duplicateOfPhotoId ?: "-"}"
                }
            android.app.AlertDialog.Builder(this@MainActivity)
                .setTitle("Copias duplicadas: ${duplicates.size}")
                .setMessage(message + if (duplicates.size > 100) "\n\nSe muestran las primeras 100 copias." else "")
                .setPositiveButton("Cerrar", null)
                .show()
        }
    }

    private fun showGpsDiagnostics() {
        lifecycleScope.launch {
            val samples = AppDatabase.get(this@MainActivity).photoDao().diagnosticSamples()
            val report = if (samples.isEmpty()) "Todavía no hay fotografías catalogadas." else
                samples.joinToString("\n\n") { photo ->
                    "${photo.displayName}\n" +
                    "Proveedor: ${Uri.parse(photo.documentUri).authority ?: "desconocido"}\n" +
                    "URI: ${photo.documentUri}\n" +
                    "Fecha EXIF: ${photo.dateTaken ?: "(ausente)"}\n" +
                    "GPS decimal: ${if (photo.latitude != null && photo.longitude != null) "${photo.latitude}, ${photo.longitude}" else "NO INTERPRETADO"}\n" +
                    "GPSLatitude: ${photo.gpsLatitudeRaw ?: "(ausente)"}  Ref: ${photo.gpsLatitudeRef ?: "-"}\n" +
                    "GPSLongitude: ${photo.gpsLongitudeRaw ?: "(ausente)"}  Ref: ${photo.gpsLongitudeRef ?: "-"}\n" +
                    "GPSDateStamp: ${photo.gpsDateStamp ?: "-"}\n" +
                    "GPSProcessingMethod: ${photo.gpsProcessingMethod ?: "-"}"
                }
            android.app.AlertDialog.Builder(this@MainActivity)
                .setTitle("Diagnóstico GPS — etiquetas originales")
                .setMessage(report)
                .setPositiveButton("Cerrar", null)
                .show()
        }
    }

    private fun requestExifPermissionThenImport(uri: Uri) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_MEDIA_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            pendingTreeUri = uri
            mediaLocationPermission.launch(Manifest.permission.ACCESS_MEDIA_LOCATION)
        } else {
            startImport(uri)
        }
    }

    private fun startImport(uri: Uri) {
        val request = OneTimeWorkRequestBuilder<FolderImportWorker>()
            .setInputData(workDataOf(FolderImportWorker.KEY_TREE_URI to uri.toString()))
            .build()
        WorkManager.getInstance(this).enqueueUniqueWork("folder-import", ExistingWorkPolicy.KEEP, request)
        status.text = "Importación en cola. Puedes salir; Android gestionará el trabajo en segundo plano."
    }

    private fun observeImport() {
        WorkManager.getInstance(this).getWorkInfosForUniqueWorkLiveData("folder-import").observe(this) { infos ->
            val info = infos?.firstOrNull() ?: return@observe
            val d = if (info.state == WorkInfo.State.SUCCEEDED) info.outputData else info.progress
            val visited = d.getInt(FolderImportWorker.KEY_VISITED, 0)
            val added = d.getInt(FolderImportWorker.KEY_ADDED, 0)
            val skipped = d.getInt(FolderImportWorker.KEY_SKIPPED, 0)
            val withDate = d.getInt(FolderImportWorker.KEY_WITH_DATE, 0)
            val withoutDate = d.getInt(FolderImportWorker.KEY_WITHOUT_DATE, 0)
            val withGps = d.getInt(FolderImportWorker.KEY_WITH_GPS, 0)
            val withoutGps = d.getInt(FolderImportWorker.KEY_WITHOUT_GPS, 0)
            val exifErrors = d.getInt(FolderImportWorker.KEY_EXIF_ERRORS, 0)
            val details = "\nCon fecha EXIF: $withDate · sin fecha: $withoutDate\nCon GPS: $withGps · sin GPS: $withoutGps · errores EXIF: $exifErrors"
            status.text = when (info.state) {
                WorkInfo.State.RUNNING, WorkInfo.State.ENQUEUED -> "Importando… revisadas $visited · nuevas $added · ya catalogadas $skipped$details"
                WorkInfo.State.SUCCEEDED -> "Importación terminada. Revisadas $visited · nuevas $added · ya catalogadas por URI $skipped$details"
                WorkInfo.State.FAILED -> "Importación fallida: ${info.outputData.getString(FolderImportWorker.KEY_ERROR) ?: "comprueba los permisos y vuelve a seleccionar la carpeta"}"
                WorkInfo.State.CANCELLED -> "Importación cancelada. Los originales permanecen intactos."
                else -> "Importación pendiente."
            }
        }
    }
}
