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

    /** Includes rows with missing GPS: otherwise the diagnostic would hide the failures. */
    @Query("SELECT * FROM photos ORDER BY importedAt DESC, id DESC LIMIT 30")
    suspend fun diagnosticSamples(): List<Photo>

    @Query("SELECT COUNT(*) FROM photos")
    suspend fun count(): Int

    @Query("SELECT * FROM photos WHERE documentUri = :uri LIMIT 1")
    suspend fun findByUri(uri: String): Photo?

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
