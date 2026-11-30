package kz.mitu.bookshelf.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(entities = [BookEntity::class], version = 1, exportSchema = false)
abstract class BookDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao

    companion object {
        private const val DATABASE_NAME = "bookshelf.db"

        @Volatile
        private var instance: BookDatabase? = null

        fun getInstance(context: Context): BookDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BookDatabase::class.java,
                    DATABASE_NAME
                ).addCallback(SeedCallback(context.applicationContext))
                    .build()
                    .also { instance = it }
            }
    }

    /**
     * Inserts the sample books only once, when the database file is first created.
     * Before, the app re-added them on every launch if the user had deleted all books.
     */
    private class SeedCallback(private val context: Context) : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                getInstance(context).bookDao()
                    .insertAll(sampleBooks.map { it.copy(id = 0).toEntity() })
            }
        }
    }
}
