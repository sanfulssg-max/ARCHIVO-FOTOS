package es.miarchivo.fotografico.importer

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.content.ContentUris
import androidx.documentfile.provider.DocumentFile
import androidx.exifinterface.media.ExifInterface
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import es.miarchivo.fotografico.data.AppDatabase
import es.miarchivo.fotografico.data.ImportRun
import es.miarchivo.fotografico.data.Photo
import kotlinx.coroutines.Dispatchers
import java.security.MessageDigest
import kotlinx.coroutines.withContext

/** SAF read-only scanner. It never copies, renames, moves or deletes original documents. */
class FolderImportWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val raw = inputData.getString(KEY_TREE_URI) ?: return@withContext Result.failure()
        val treeUri = Uri.parse(raw)
        val root = DocumentFile.fromTreeUri(applicationContext, treeUri) ?: return@withContext Result.failure()
        val dao = AppDatabase.get(applicationContext).photoDao()
        val runId = dao.insertImportRun(ImportRun(sourceTreeUri = raw, startedAt = System.currentTimeMillis()))
        var examined = 0; var added = 0; var skipped = 0
        var withDate = 0; var withoutDate = 0; var withGps = 0; var withoutGps = 0; var exifErrors = 0
        fun progress() = workDataOf(
            KEY_VISITED to examined, KEY_ADDED to added, KEY_SKIPPED to skipped,
            KEY_WITH_DATE to withDate, KEY_WITHOUT_DATE to withoutDate,
            KEY_WITH_GPS to withGps, KEY_WITHOUT_GPS to withoutGps, KEY_EXIF_ERRORS to exifErrors
        )
        suspend fun finish(status: String) {
            dao.finishImportRun(runId, System.currentTimeMillis(), examined, added, skipped,
                withDate, withoutDate, withGps, withoutGps, exifErrors, status)
        }
        val stack = ArrayDeque<Pair<DocumentFile, String>>()
        stack.add(root to "")
        try {
            while (stack.isNotEmpty()) {
                if (isStopped) { finish("CANCELLED"); return@withContext Result.failure(progress()) }
                val (dir, parentPath) = stack.removeLast()
                for (child in dir.listFiles()) {
                    if (isStopped) { finish("CANCELLED"); return@withContext Result.failure(progress()) }
                    if (child.isDirectory) {
                        stack.add(child to (parentPath + child.name.orEmpty() + "/"))
                    } else if (child.isFile && isImage(child.name, child.type)) {
                        examined++
                        val uri = child.uri.toString()
                        val existing = dao.findByUri(uri)
                        if (existing != null) {
                            // Re-read EXIF on every scan so a permission granted in a newer app
                            // version can repair GPS metadata stored by an earlier import.
                            val exif = readExif(child.uri)
                            if (exif.failed) exifErrors++
                            if (exif.date == null) withoutDate++ else withDate++
                            if (exif.gps == null) withoutGps++ else withGps++
                            dao.refreshExif(
                                uri, exif.date, exif.gps?.first, exif.gps?.second,
                                exif.latitudeRaw, exif.latitudeRef, exif.longitudeRaw, exif.longitudeRef,
                                exif.gpsDate, exif.gpsMethod, System.currentTimeMillis()
                            )
                            skipped++
                        } else {
                            // Hash the original stream without copying or modifying the source file.
                            // A null hash never blocks import; URI uniqueness remains the fallback.
                            val sha256 = sha256Of(child.uri)
                            // Identical files are retained as separate catalogue entries so the
                            // user can see every folder/location. The relation marks later copies.
                            val duplicateOf = if (sha256 != null) dao.findOriginalBySha256(sha256)?.id else null
                            val exif = readExif(child.uri)
                            if (exif.failed) exifErrors++
                            if (exif.date == null) withoutDate++ else withDate++
                            if (exif.gps == null) withoutGps++ else withGps++
                            val photo = Photo(
                                documentUri = uri,
                                displayName = child.name ?: "imagen-$examined",
                                relativePath = parentPath,
                                sizeBytes = child.length().coerceAtLeast(0),
                                modifiedMillis = child.lastModified().coerceAtLeast(0),
                                dateTaken = exif.date,
                                latitude = exif.gps?.first,
                                longitude = exif.gps?.second,
                                gpsLatitudeRaw = exif.latitudeRaw,
                                gpsLatitudeRef = exif.latitudeRef,
                                gpsLongitudeRaw = exif.longitudeRaw,
                                gpsLongitudeRef = exif.longitudeRef,
                                gpsDateStamp = exif.gpsDate,
                                gpsProcessingMethod = exif.gpsMethod,
                                sha256 = sha256,
                                duplicateOfPhotoId = duplicateOf
                            )
                            if (dao.insert(photo) != -1L) added++ else skipped++
                        }
                        if (examined % 25 == 0) setProgress(progress())
                    }
                }
            }
            finish("SUCCESS")
            setProgress(progress())
            Result.success(progress().also { /* final counts are also persisted in import_runs */ })
        } catch (_: SecurityException) {
            finish("PERMISSION_ERROR")
            Result.failure(progress().let { workDataOf(KEY_ERROR to "Permiso SAF revocado. Vuelve a seleccionar la carpeta.", KEY_VISITED to examined, KEY_ADDED to added, KEY_SKIPPED to skipped) })
        } catch (_: Exception) {
            finish("ERROR")
            Result.retry()
        }
    }

    private fun sha256Of(uri: Uri): String? {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            val stream = applicationContext.contentResolver.openInputStream(uri) ?: return null
            stream.use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    if (read > 0) digest.update(buffer, 0, read)
                }
            }
            digest.digest().joinToString("") { byte -> "%02x".format(byte) }
        } catch (_: Exception) { null }
    }

    private data class ExifRead(
        val date: String?, val gps: Pair<Double, Double>?, val failed: Boolean,
        val latitudeRaw: String? = null, val latitudeRef: String? = null,
        val longitudeRaw: String? = null, val longitudeRef: String? = null,
        val gpsDate: String? = null, val gpsMethod: String? = null
    )

    private fun isImage(name: String?, mime: String?): Boolean {
        val n = name.orEmpty().lowercase()
        return mime?.startsWith("image/") == true || listOf(".jpg", ".jpeg", ".png", ".webp", ".heic", ".heif", ".tif", ".tiff", ".dng", ".arw", ".cr2", ".cr3", ".nef", ".orf", ".rw2").any(n::endsWith)
    }

    /**
     * SAF normally gives direct document access. When the selected document is backed by
     * MediaProvider, convert its image document ID to a MediaStore URI and request the
     * unredacted original. Android redacts GPS EXIF from MediaStore streams unless the
     * app has ACCESS_MEDIA_LOCATION and uses setRequireOriginal().
     */
    private fun exifReadUri(uri: Uri): Uri {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return uri
        return try {
            val mediaUri = when (uri.authority) {
                "media" -> uri
                "com.android.providers.media.documents" -> {
                    val documentId = DocumentsContract.getDocumentId(uri)
                    val parts = documentId.split(":", limit = 2)
                    if (parts.size == 2 && parts[0] == "image") {
                        val id = parts[1].toLongOrNull()
                        if (id != null) ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id) else uri
                    } else uri
                }
                else -> uri
            }
            if (mediaUri.authority == "media") MediaStore.setRequireOriginal(mediaUri) else mediaUri
        } catch (_: Exception) {
            uri
        }
    }

    private fun readExif(uri: Uri): ExifRead = try {
        val resolver = applicationContext.contentResolver
        val preferredUri = exifReadUri(uri)
        val preferredStream = try {
            resolver.openInputStream(preferredUri)
        } catch (_: Exception) {
            null
        }
        // Some document providers do not accept MediaStore's requireOriginal query.
        val stream = preferredStream ?: if (preferredUri != uri) resolver.openInputStream(uri) else null
        stream?.use { input ->
            val exif = ExifInterface(input)
            val rawDate = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                ?: exif.getAttribute(ExifInterface.TAG_DATETIME_DIGITIZED)
                ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
            val date = rawDate?.let(::normalizeExifDate)
            // Preserve the original GPS tags as read from the selected SAF document.
            // Do not treat 0,0 as "missing": it is a valid coordinate pair (Gulf of Guinea).
            val latRaw = exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE)
            val latRef = exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE_REF)
            val lonRaw = exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE)
            val lonRef = exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF)
            val latLong = FloatArray(2)
            val hasLatLong = exif.getLatLong(latLong)
            val gps = if (hasLatLong && latLong.all { it.isFinite() } &&
                latLong[0] in -90f..90f && latLong[1] in -180f..180f)
                latLong[0].toDouble() to latLong[1].toDouble() else null
            ExifRead(
                date, gps, false, latRaw, latRef, lonRaw, lonRef,
                exif.getAttribute(ExifInterface.TAG_GPS_DATESTAMP),
                exif.getAttribute(ExifInterface.TAG_GPS_PROCESSING_METHOD)
            )
        } ?: ExifRead(null, null, true)
    } catch (_: Exception) { ExifRead(null, null, true) }

    private fun normalizeExifDate(value: String): String? = try {
        val datePart = value.substringBefore(' ').replace(':', '-')
        if (datePart.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) datePart else null
    } catch (_: Exception) { null }

    companion object {
        const val KEY_TREE_URI = "tree_uri"
        const val KEY_VISITED = "visited"
        const val KEY_ADDED = "added"
        const val KEY_SKIPPED = "skipped"
        const val KEY_WITH_DATE = "with_date"
        const val KEY_WITHOUT_DATE = "without_date"
        const val KEY_WITH_GPS = "with_gps"
        const val KEY_WITHOUT_GPS = "without_gps"
        const val KEY_EXIF_ERRORS = "exif_errors"
        const val KEY_ERROR = "error"
    }
}
