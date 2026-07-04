package com.example.data.local

import androidx.room.*
import com.example.data.model.Person
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonDao {
    @Query("SELECT * FROM people WHERE userId = :userId ORDER BY name ASC")
    fun getAllPeople(userId: String): Flow<List<Person>>

    @Query("SELECT * FROM people WHERE id = :id LIMIT 1")
    fun getPersonById(id: String): Flow<Person?>

    @Query("SELECT * FROM people WHERE id = :id LIMIT 1")
    suspend fun getPersonByIdSync(id: String): Person?

    @Query("SELECT * FROM people WHERE userId = :userId")
    suspend fun getPeopleSync(userId: String): List<Person>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPerson(person: Person)

    @Delete
    suspend fun deletePerson(person: Person)

    @Query("DELETE FROM people WHERE id = :id")
    suspend fun deletePersonById(id: String)
}
