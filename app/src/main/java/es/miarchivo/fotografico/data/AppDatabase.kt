package es.miarchivo.fotografico.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.RoomDatabase

@Database(entities = [Photo::class, ImportRun::class], version = 5, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun photoDao(): PhotoDao
    companion object {
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE photos ADD COLUMN sha256 TEXT")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_photos_sha256 ON photos(sha256)")
            }
        }
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Keep every physical file in the catalogue; SHA-256 is a non-unique grouping key.
                db.execSQL("DROP INDEX IF EXISTS index_photos_sha256")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_photos_sha256 ON photos(sha256)")
                db.execSQL("ALTER TABLE photos ADD COLUMN duplicateOfPhotoId INTEGER")
            }
        }
        @Volatile private var INSTANCE: AppDatabase? = null
        fun get(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "mi_archivo_fotografico.db")
                .addMigrations(MIGRATION_3_4, MIGRATION_4_5)
                .build().also { INSTANCE = it }
        }
    }
}
