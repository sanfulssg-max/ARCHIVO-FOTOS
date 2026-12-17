package es.miarchivo.fotografico.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "photos", indices = [Index(value = ["documentUri"], unique = true), Index(value = ["dateTaken"]), Index(value = ["sha256"])])
data class Photo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val documentUri: String,
    val displayName: String,
    val relativePath: String,
    val sizeBytes: Long,
    val modifiedMillis: Long,
    val dateTaken: String?,
    val latitude: Double?,
    val longitude: Double?,
    val gpsLatitudeRaw: String? = null,
    val gpsLatitudeRef: String? = null,
    val gpsLongitudeRaw: String? = null,
    val gpsLongitudeRef: String? = null,
    val gpsDateStamp: String? = null,
    val gpsProcessingMethod: String? = null,
    val importedAt: Long = System.currentTimeMillis(),
    val favorite: Boolean = false,
    val album: String? = null,
    val city: String? = null,
    val province: String? = null,
    /** SHA-256 of original bytes; null when provider denies a stable readable stream. */
    val sha256: String? = null,
    /** Points to the first catalogued copy when identical bytes exist at another URI. */
    val duplicateOfPhotoId: Long? = null
)
