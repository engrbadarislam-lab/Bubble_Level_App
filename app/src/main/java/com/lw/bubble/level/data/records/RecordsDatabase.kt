package com.lw.bubble.level.data.records

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Database(entities = [NoteEntity::class, TaskEntity::class], version = 1, exportSchema = false)
abstract class RecordsDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun taskDao(): TaskDao

    companion object {
        @Volatile private var INSTANCE: RecordsDatabase? = null

        fun get(context: Context): RecordsDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RecordsDatabase::class.java,
                    "records.db",
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
    }
}

/** Thin repository so ViewModels don't touch Room types directly. */
class RecordsRepository(context: Context) {
    private val db = RecordsDatabase.get(context)
    private val noteDao = db.noteDao()
    private val taskDao = db.taskDao()

    val notes: Flow<List<NoteEntity>> = noteDao.observeAll()
    val tasks: Flow<List<TaskEntity>> = taskDao.observeAll()

    suspend fun getNote(id: Long): NoteEntity? = noteDao.getById(id)
    suspend fun saveNote(note: NoteEntity): Long = noteDao.upsert(note)
    suspend fun deleteNote(note: NoteEntity) = noteDao.delete(note)

    suspend fun addTask(content: String) = taskDao.insert(TaskEntity(content = content))
    suspend fun updateTask(task: TaskEntity) = taskDao.update(task)
    suspend fun deleteTask(task: TaskEntity) = taskDao.delete(task)
}
