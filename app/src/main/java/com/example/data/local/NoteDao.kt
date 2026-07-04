package com.example.data.local

import androidx.room.*
import com.example.data.model.Note
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE userId = :userId ORDER BY timestamp DESC")
    fun getAllNotes(userId: String): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE personId = :personId AND userId = :userId ORDER BY timestamp DESC")
    fun getNotesForPerson(personId: String, userId: String): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE date = :date AND userId = :userId LIMIT 1")
    fun getNoteForDate(date: String, userId: String): Flow<Note?>

    @Query("SELECT * FROM notes WHERE date = :date AND userId = :userId LIMIT 1")
    suspend fun getNoteForDateSync(date: String, userId: String): Note?

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    suspend fun getNoteByIdSync(id: String): Note?

    @Query("SELECT * FROM notes WHERE userId = :userId")
    suspend fun getNotesSync(userId: String): List<Note>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: Note)

    @Delete
    suspend fun deleteNote(note: Note)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNoteById(id: String)
}
