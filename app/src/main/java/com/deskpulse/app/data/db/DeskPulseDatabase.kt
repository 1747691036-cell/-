package com.deskpulse.app.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import com.deskpulse.app.data.model.TodoCategory
import com.deskpulse.app.data.model.TodoItem
import com.deskpulse.app.data.model.TodoPriority
import com.deskpulse.app.data.model.WorkSessionRecord
import kotlinx.coroutines.flow.Flow

class DeskPulseConverters {
    @TypeConverter fun fromPriority(v: TodoPriority): String = v.name
    @TypeConverter fun toPriority(v: String): TodoPriority = TodoPriority.valueOf(v)
    @TypeConverter fun fromCategory(v: TodoCategory): String = v.name
    @TypeConverter fun toCategory(v: String): TodoCategory = TodoCategory.valueOf(v)
}

@Dao
interface TodoDao {
    @Query("SELECT * FROM todo_items ORDER BY isCompleted ASC, isPinnedFocus DESC, sortOrder ASC, createdAt DESC")
    fun observeAll(): Flow<List<TodoItem>>

    @Query("SELECT * FROM todo_items WHERE isPinnedFocus = 1 AND isCompleted = 0 LIMIT 1")
    fun observePinnedFocus(): Flow<TodoItem?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TodoItem): Long

    @Update
    suspend fun update(item: TodoItem)

    @Update
    suspend fun updateAll(items: List<TodoItem>)

    @Delete
    suspend fun delete(item: TodoItem)

    @Query("UPDATE todo_items SET isPinnedFocus = 0")
    suspend fun clearPinnedFocus()

    @Query("UPDATE todo_items SET isPinnedFocus = 1 WHERE id = :id")
    suspend fun setPinnedFocus(id: Long)

    @Query("DELETE FROM todo_items WHERE isCompleted = 1")
    suspend fun deleteCompleted()

    @Query("SELECT * FROM todo_items WHERE isCompleted = 0 ORDER BY isPinnedFocus DESC, sortOrder ASC, createdAt DESC LIMIT 6")
    suspend fun getPendingSnapshot(): List<TodoItem>

    @Query("UPDATE todo_items SET isCompleted = 1, isPinnedFocus = 0 WHERE id = :id")
    suspend fun markCompletedById(id: Long)
}

@Dao
interface WorkSessionDao {
    @Query("SELECT * FROM work_session_records ORDER BY endedAt DESC LIMIT 30")
    fun observeRecent(): Flow<List<WorkSessionRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: WorkSessionRecord)
}

@Database(
    entities = [TodoItem::class, WorkSessionRecord::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(DeskPulseConverters::class)
abstract class DeskPulseDatabase : RoomDatabase() {
    abstract fun todoDao(): TodoDao
    abstract fun workSessionDao(): WorkSessionDao

    companion object {
        fun build(context: Context): DeskPulseDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                DeskPulseDatabase::class.java,
                "deskpulse.db"
            ).build()
    }
}
