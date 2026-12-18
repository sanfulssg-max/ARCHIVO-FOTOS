package es.miarchivo.fotografico.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PhotoDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(photo: Photo): Long

    @Query("SELECT * FROM photos ORDER BY dateTaken DESC, displayName COLLATE NOCASE")
    fun observeAll(): Flow<List<Photo>>

    /** Local catalogue filter. Dates are stored as ISO yyyy-MM-dd; location searches
     * currently match manually populated city/province fields and the SAF folder path. */
    @Query("SELECT * FROM photos WHERE (:datePrefix IS NULL OR dateTaken LIKE :datePrefix || '%') AND (:locationQuery IS NULL OR city LIKE '%' || :locationQuery || '%' OR province LIKE '%' || :locationQuery || '%' OR relativePath LIKE '%' || :locationQuery || '%') ORDER BY dateTaken DESC, displayName COLLATE NOCASE LIMIT 500")
    suspend fun findFiltered(datePrefix: String?, locationQuery: String?): List<Photo>

    /** Includes rows with missing GPS: otherwise the diagnostic would hide the failures. */
    @Query("SELECT * FROM photos ORDER BY importedAt DESC, id DESC LIMIT 30")
    suspend fun diagnosticSamples(): List<Photo>

    @Query("SELECT COUNT(*) FROM photos")
    suspend fun count(): Int

    @Query("SELECT * FROM photos WHERE documentUri = :uri LIMIT 1")
    suspend fun findByUri(uri: String): Photo?

    /** Refresh EXIF metadata for already catalogued documents without creating duplicates. */
    @Query("UPDATE photos SET dateTaken=COALESCE(:dateTaken, dateTaken), latitude=COALESCE(:latitude, latitude), longitude=COALESCE(:longitude, longitude), gpsLatitudeRaw=COALESCE(:latitudeRaw, gpsLatitudeRaw), gpsLatitudeRef=COALESCE(:latitudeRef, gpsLatitudeRef), gpsLongitudeRaw=COALESCE(:longitudeRaw, gpsLongitudeRaw), gpsLongitudeRef=COALESCE(:longitudeRef, gpsLongitudeRef), gpsDateStamp=COALESCE(:gpsDate, gpsDateStamp), gpsProcessingMethod=COALESCE(:gpsMethod, gpsProcessingMethod), importedAt=:updatedAt WHERE documentUri=:uri")
    suspend fun refreshExif(uri: String, dateTaken: String?, latitude: Double?, longitude: Double?, latitudeRaw: String?, latitudeRef: String?, longitudeRaw: String?, longitudeRef: String?, gpsDate: String?, gpsMethod: String?, updatedAt: Long)

    @Query("SELECT * FROM photos WHERE sha256 = :sha256 AND duplicateOfPhotoId IS NULL ORDER BY id LIMIT 1")
    suspend fun findOriginalBySha256(sha256: String): Photo?

    @Query("SELECT * FROM photos WHERE duplicateOfPhotoId IS NOT NULL ORDER BY displayName COLLATE NOCASE")
    fun observeDuplicates(): Flow<List<Photo>>

    @Query("SELECT COUNT(*) FROM photos WHERE duplicateOfPhotoId IS NOT NULL")
    suspend fun duplicateCount(): Int

    @Insert
    suspend fun insertImportRun(run: ImportRun): Long

    @Query("UPDATE import_runs SET finishedAt=:finishedAt, examined=:examined, added=:added, alreadyCatalogued=:alreadyCatalogued, withCaptureDate=:withCaptureDate, withoutCaptureDate=:withoutCaptureDate, withGps=:withGps, withoutGps=:withoutGps, exifErrors=:exifErrors, status=:status WHERE id=:id")
    suspend fun finishImportRun(id: Long, finishedAt: Long, examined: Int, added: Int, alreadyCatalogued: Int, withCaptureDate: Int, withoutCaptureDate: Int, withGps: Int, withoutGps: Int, exifErrors: Int, status: String)

    @Query("SELECT * FROM import_runs ORDER BY startedAt DESC LIMIT 20")
    fun observeImportRuns(): Flow<List<ImportRun>>
}
