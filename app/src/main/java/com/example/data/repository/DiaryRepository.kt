package com.example.data.repository

import android.util.Log
import com.example.data.local.NoteDao
import com.example.data.local.PersonDao
import com.example.data.model.Note
import com.example.data.model.Person
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await

class DiaryRepository(
    private val personDao: PersonDao,
    private val noteDao: NoteDao
) {
    private val TAG = "DiaryRepository"

    fun getAllPeople(userId: String): Flow<List<Person>> = personDao.getAllPeople(userId)

    fun getPersonById(id: String): Flow<Person?> = personDao.getPersonById(id)

    suspend fun insertPerson(person: Person) {
        val updatedPerson = person.copy(lastUpdated = System.currentTimeMillis())
        personDao.insertPerson(updatedPerson)
        uploadPersonToFirestore(updatedPerson)
    }

    suspend fun deletePerson(person: Person) {
        personDao.deletePerson(person)
        deletePersonFromFirestore(person.id)
    }

    fun getAllNotes(userId: String): Flow<List<Note>> = noteDao.getAllNotes(userId)

    fun getNotesForPerson(personId: String, userId: String): Flow<List<Note>> = 
        noteDao.getNotesForPerson(personId, userId)

    fun getNoteForDate(date: String, userId: String): Flow<Note?> = 
        noteDao.getNoteForDate(date, userId)

    suspend fun insertNote(note: Note) {
        val updatedNote = note.copy(lastUpdated = System.currentTimeMillis())
        noteDao.insertNote(updatedNote)
        uploadNoteToFirestore(updatedNote)
    }

    suspend fun deleteNote(note: Note) {
        noteDao.deleteNote(note)
        deleteNoteFromFirestore(note.id)
    }

    // --- Firebase Check & Configuration ---
    fun isFirebaseAvailable(): Boolean {
        return try {
            FirebaseApp.getInstance()
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun getFirestore(): FirebaseFirestore? {
        return if (isFirebaseAvailable()) {
            try {
                FirebaseFirestore.getInstance()
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }

    // --- Background Upload Helpers (LWW / Safe Caching) ---
    private suspend fun uploadPersonToFirestore(person: Person) {
        val db = getFirestore() ?: return
        try {
            db.collection("people")
                .document(person.id)
                .set(person)
                .await()
            Log.d(TAG, "Uploaded person successfully: ${person.id}")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to upload person to Firestore (running offline): ${e.message}")
        }
    }

    private suspend fun deletePersonFromFirestore(personId: String) {
        val db = getFirestore() ?: return
        try {
            db.collection("people")
                .document(personId)
                .delete()
                .await()
            Log.d(TAG, "Deleted person successfully from Firestore: $personId")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to delete person from Firestore: ${e.message}")
        }
    }

    private suspend fun uploadNoteToFirestore(note: Note) {
        val db = getFirestore() ?: return
        try {
            db.collection("notes")
                .document(note.id)
                .set(note)
                .await()
            Log.d(TAG, "Uploaded note successfully: ${note.id}")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to upload note to Firestore (running offline): ${e.message}")
        }
    }

    private suspend fun deleteNoteFromFirestore(noteId: String) {
        val db = getFirestore() ?: return
        try {
            db.collection("notes")
                .document(noteId)
                .delete()
                .await()
            Log.d(TAG, "Deleted note successfully from Firestore: $noteId")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to delete note from Firestore: ${e.message}")
        }
    }

    // --- Two-Way Cloud Sync (Offline/Online Sync Manager) ---
    suspend fun syncWithCloud(userId: String, onSyncComplete: (Boolean) -> Unit) {
        val db = getFirestore()
        if (db == null) {
            Log.i(TAG, "Firebase Firestore is unavailable. Sync skipped.")
            onSyncComplete(false)
            return
        }

        try {
            // 1. SYNC PEOPLE
            val remotePeopleQuery = db.collection("people")
                .whereEqualTo("userId", userId)
                .get()
                .await()

            val remotePeople = remotePeopleQuery.toObjects(Person::class.java)
            val localPeople = personDao.getPeopleSync(userId)

            val localPeopleMap = localPeople.associateBy { it.id }
            val remotePeopleMap = remotePeople.associateBy { it.id }

            // Sync People LWW
            val allPeopleIds = localPeopleMap.keys + remotePeopleMap.keys
            for (id in allPeopleIds) {
                val local = localPeopleMap[id]
                val remote = remotePeopleMap[id]

                if (local != null && remote != null) {
                    if (local.lastUpdated > remote.lastUpdated) {
                        // Local is newer: upload to firestore
                        db.collection("people").document(id).set(local).await()
                    } else if (remote.lastUpdated > local.lastUpdated) {
                        // Remote is newer: update local room database
                        personDao.insertPerson(remote)
                    }
                } else if (local != null) {
                    // Only exists locally: upload to firestore
                    db.collection("people").document(id).set(local).await()
                } else if (remote != null) {
                    // Only exists remotely: save to local Room
                    personDao.insertPerson(remote)
                }
            }

            // 2. SYNC NOTES
            val remoteNotesQuery = db.collection("notes")
                .whereEqualTo("userId", userId)
                .get()
                .await()

            val remoteNotes = remoteNotesQuery.toObjects(Note::class.java)
            val localNotes = noteDao.getNotesSync(userId)

            val localNotesMap = localNotes.associateBy { it.id }
            val remoteNotesMap = remoteNotes.associateBy { it.id }

            val allNotesIds = localNotesMap.keys + remoteNotesMap.keys
            for (id in allNotesIds) {
                val local = localNotesMap[id]
                val remote = remoteNotesMap[id]

                if (local != null && remote != null) {
                    if (local.lastUpdated > remote.lastUpdated) {
                        db.collection("notes").document(id).set(local).await()
                    } else if (remote.lastUpdated > local.lastUpdated) {
                        noteDao.insertNote(remote)
                    }
                } else if (local != null) {
                    db.collection("notes").document(id).set(local).await()
                } else if (remote != null) {
                    noteDao.insertNote(remote)
                }
            }

            Log.d(TAG, "Two-way cloud synchronization completed successfully!")
            onSyncComplete(true)
        } catch (e: Exception) {
            Log.e(TAG, "Error during cloud synchronization: ${e.message}", e)
            onSyncComplete(false)
        }
    }
}
