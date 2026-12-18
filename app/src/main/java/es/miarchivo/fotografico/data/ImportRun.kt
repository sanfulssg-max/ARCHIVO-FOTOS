package es.miarchivo.fotografico.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Persisted audit summary for each folder scan; contains metadata, never image bytes. */
@Entity(tableName = "import_runs")
data class ImportRun(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceTreeUri: String,
    val startedAt: Long,
    val finishedAt: Long? = null,
    val examined: Int = 0,
    val added: Int = 0,
    val alreadyCatalogued: Int = 0,
    val withCaptureDate: Int = 0,
    val withoutCaptureDate: Int = 0,
    val withGps: Int = 0,
    val withoutGps: Int = 0,
    val exifErrors: Int = 0,
    val status: String = "RUNNING"
)
