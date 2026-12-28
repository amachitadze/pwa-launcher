package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "pwa_apps")
data class PwaApp(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val url: String,
    val iconBase64: String?,
    val addedAt: Long = System.currentTimeMillis(),
    val position: Int = 0,
    val isFavorite: Boolean = false,
    val cardSize: String = "1x1", // "1x1", "1x2", "2x1", "2x2"
    val category: String = "მთავარი"
)

@Entity(
    tableName = "app_categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class AppCategory(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val position: Int = 0
)

@Dao
interface PwaAppDao {
    @Query("SELECT * FROM pwa_apps ORDER BY isFavorite DESC, position ASC, addedAt DESC")
    fun getAllApps(): Flow<List<PwaApp>>

    @Query("SELECT * FROM pwa_apps ORDER BY isFavorite DESC, position ASC, addedAt DESC")
    suspend fun getAllAppsList(): List<PwaApp>

    @Query("DELETE FROM pwa_apps")
    suspend fun deleteAllApps()

    @Query("DELETE FROM app_categories")
    suspend fun deleteAllCategories()

    /** Swaps the local data in one transaction, so a failure leaves it untouched. */
    @Transaction
    suspend fun replaceAll(apps: List<PwaApp>, categories: List<AppCategory>) {
        deleteAllApps()
        deleteAllCategories()
        apps.forEach { insertApp(it) }
        categories.forEach { insertCategory(it) }
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertApp(app: PwaApp)

    @Delete
    suspend fun deleteApp(app: PwaApp)

    @Update
    suspend fun updateApp(app: PwaApp)

    // Categories
    @Query("SELECT * FROM app_categories ORDER BY position ASC, id ASC")
    fun getAllCategories(): Flow<List<AppCategory>>

    @Query("SELECT * FROM app_categories ORDER BY position ASC, id ASC")
    suspend fun getAllCategoriesList(): List<AppCategory>

    @Query("SELECT COUNT(*) FROM app_categories")
    suspend fun getCategoryCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategory(category: AppCategory)

    @Delete
    suspend fun deleteCategory(category: AppCategory)

    @Update
    suspend fun updateCategory(category: AppCategory)
}

/**
 * Updates must keep the user's data. When an entity changes: raise [version], add the step
 * (for added columns or tables: autoMigrations = [AutoMigration(from = 4, to = 5)]) and commit
 * the new file in app/schemas. CI fails while that file is missing or out of date.
 */
@Database(entities = [PwaApp::class, AppCategory::class], version = 4, exportSchema = true)
abstract class PwaDatabase : RoomDatabase() {
    abstract fun pwaAppDao(): PwaAppDao

    companion object {
        @Volatile
        private var INSTANCE: PwaDatabase? = null

        fun getDatabase(context: Context): PwaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PwaDatabase::class.java,
                    "pwa_database"
                )
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class PwaRepository(private val dao: PwaAppDao) {
    val allApps: Flow<List<PwaApp>> = dao.getAllApps()
    val allCategories: Flow<List<AppCategory>> = dao.getAllCategories()

    suspend fun getAllCategoriesList(): List<AppCategory> = dao.getAllCategoriesList()

    suspend fun getAllAppsList(): List<PwaApp> = dao.getAllAppsList()

    suspend fun replaceAll(apps: List<PwaApp>, categories: List<AppCategory>) = dao.replaceAll(apps, categories)

    suspend fun getCategoryCount(): Int = dao.getCategoryCount()

    suspend fun insert(app: PwaApp) {
        dao.insertApp(app)
    }

    suspend fun delete(app: PwaApp) {
        dao.deleteApp(app)
    }

    suspend fun update(app: PwaApp) {
        dao.updateApp(app)
    }

    suspend fun insertCategory(category: AppCategory) {
        dao.insertCategory(category)
    }

    suspend fun deleteCategory(category: AppCategory) {
        dao.deleteCategory(category)
    }

    suspend fun updateCategory(category: AppCategory) {
        dao.updateCategory(category)
    }
}
