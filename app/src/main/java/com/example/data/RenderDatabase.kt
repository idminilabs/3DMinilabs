package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface RenderHistoryDao {
    @Query("SELECT * FROM render_history ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<RenderRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: RenderRecord): Long

    @Query("DELETE FROM render_history WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(entities = [RenderRecord::class], version = 1, exportSchema = false)
abstract class RenderDatabase : RoomDatabase() {
    abstract fun renderHistoryDao(): RenderHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: RenderDatabase? = null

        fun getInstance(context: Context): RenderDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RenderDatabase::class.java,
                    "forma3d_renders.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
