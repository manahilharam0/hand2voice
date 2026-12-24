package com.lr.hand2voice

import android.content.Context
import androidx.room.*
import java.text.SimpleDateFormat
import java.util.*

// ============================================================
//  ENTITY — ek history entry
// ============================================================
@Entity(tableName = "conversation_history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val sentence: String,
    val timestamp: Long = System.currentTimeMillis()
) {
    fun formattedTime(): String {
        val sdf = SimpleDateFormat("dd MMM yyyy  •  hh:mm a", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun formattedDate(): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }
}

// ============================================================
//  DAO
// ============================================================
@Dao
interface HistoryDao {
    @Query("SELECT * FROM conversation_history ORDER BY timestamp DESC")
    fun getAll(): List<HistoryEntity>

    @Insert
    fun insert(entry: HistoryEntity)

    @Delete
    fun delete(entry: HistoryEntity)

    @Query("DELETE FROM conversation_history")
    fun deleteAll()

    // ← ProfileActivity ke liye count
    @Query("SELECT COUNT(*) FROM conversation_history")
    fun getCount(): Int
}

// ============================================================
//  DATABASE
// ============================================================
@Database(entities = [HistoryEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "hand2voice_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}