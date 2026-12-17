package es.miarchivo.fotografico.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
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
    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            try {
                // Persist read access so WorkManager can continue after the picker activity closes.
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                startImport(uri)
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
            text = "Versión Android nativa 0.6.1-alpha6\n\nSelecciona una carpeta. La aplicación leerá sus fotografías y subcarpetas sin mover ni borrar los originales. El catálogo queda en el almacenamiento privado de esta aplicación."
            textSize = 16f; setPadding(0, 24, 0, 24)
        })
        layout.addView(Button(this).apply { text = "Seleccionar carpeta de fotografías"; setOnClickListener { picker.launch(null) } })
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
