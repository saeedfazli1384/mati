package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.Note
import com.example.data.model.Person
import com.example.data.repository.DiaryRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class DiaryViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "DiaryViewModel"
    private val context = application.applicationContext

    private val database = AppDatabase.getDatabase(context)
    val repository = DiaryRepository(database.personDao(), database.noteDao())

    // --- Authentication State ---
    private val _currentUserId = MutableStateFlow("local_user")
    val currentUserId: StateFlow<String> = _currentUserId.asStateFlow()

    private val _currentUserEmail = MutableStateFlow<String?>(null)
    val currentUserEmail: StateFlow<String?> = _currentUserEmail.asStateFlow()

    private val _isUserLoggedIn = MutableStateFlow(false)
    val isUserLoggedIn: StateFlow<Boolean> = _isUserLoggedIn.asStateFlow()

    // --- Sync State ---
    private val _syncState = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val syncState: StateFlow<SyncStatus> = _syncState.asStateFlow()

    // --- Search & Filtering ---
    val searchQuery = MutableStateFlow("")

    init {
        // Initialize Auth state if Firebase is available
        checkAuthState()
    }

    fun checkAuthState() {
        if (repository.isFirebaseAvailable()) {
            try {
                val auth = FirebaseAuth.getInstance()
                val user = auth.currentUser
                if (user != null) {
                    _currentUserId.value = user.uid
                    _currentUserEmail.value = user.email
                    _isUserLoggedIn.value = true
                    // Automatically trigger sync on app launch if authenticated
                    syncData()
                } else {
                    _currentUserId.value = "local_user"
                    _currentUserEmail.value = null
                    _isUserLoggedIn.value = false
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error checking Auth state: ${e.message}")
                _currentUserId.value = "local_user"
                _isUserLoggedIn.value = false
            }
        } else {
            _currentUserId.value = "local_user"
            _isUserLoggedIn.value = false
        }
    }

    // --- People Management Flow ---
    val people: StateFlow<List<Person>> = combine(
        _currentUserId,
        searchQuery
    ) { userId, query ->
        userId to query
    }.flatMapLatest { (userId, query) ->
        repository.getAllPeople(userId).map { list ->
            if (query.isBlank()) {
                list
            } else {
                list.filter { it.name.contains(query, ignoreCase = true) }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun getPersonById(id: String): Flow<Person?> {
        return repository.getPersonById(id)
    }

    // --- Notes Flow ---
    fun getNotesForPerson(personId: String): Flow<List<Note>> {
        return repository.getNotesForPerson(personId, _currentUserId.value)
    }

    // --- Selected Date Daily Note ---
    private val _selectedDate = MutableStateFlow("")
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    val currentDailyNote: StateFlow<Note?> = combine(
        _selectedDate,
        _currentUserId
    ) { date, userId ->
        date to userId
    }.flatMapLatest { (date, userId) ->
        if (date.isBlank()) flowOf(null)
        else repository.getNoteForDate(date, userId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    fun selectDate(date: String) {
        _selectedDate.value = date
    }

    // --- UI Actions & Mutators ---
    fun addPerson(name: String, description: String, imageUri: Uri?, onComplete: () -> Unit) {
        viewModelScope.launch {
            try {
                var finalImageUrl = ""
                if (imageUri != null) {
                    finalImageUrl = saveImageLocallyAndUpload(imageUri)
                }

                val newPerson = Person(
                    name = name,
                    description = description,
                    imageUrl = finalImageUrl,
                    userId = _currentUserId.value
                )
                repository.insertPerson(newPerson)
                onComplete()
            } catch (e: Exception) {
                Log.e(TAG, "Error adding person: ${e.message}")
            }
        }
    }

    fun updatePerson(person: Person, name: String, description: String, imageUri: Uri?, onComplete: () -> Unit) {
        viewModelScope.launch {
            try {
                var finalImageUrl = person.imageUrl
                if (imageUri != null) {
                    finalImageUrl = saveImageLocallyAndUpload(imageUri)
                }

                val updatedPerson = person.copy(
                    name = name,
                    description = description,
                    imageUrl = finalImageUrl
                )
                repository.insertPerson(updatedPerson)
                onComplete()
            } catch (e: Exception) {
                Log.e(TAG, "Error updating person: ${e.message}")
            }
        }
    }

    fun deletePerson(person: Person, onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.deletePerson(person)
            onComplete()
        }
    }

    fun saveDailyNoteText(date: String, text: String, personId: String? = null) {
        viewModelScope.launch {
            val existingNote = currentDailyNote.value ?: repository.getNoteForDate(date, _currentUserId.value).firstOrNull()
            val noteToSave = if (existingNote != null) {
                existingNote.copy(
                    text = text,
                    personId = personId ?: existingNote.personId,
                    timestamp = System.currentTimeMillis()
                )
            } else {
                Note(
                    date = date,
                    personId = personId,
                    text = text,
                    userId = _currentUserId.value
                )
            }
            repository.insertNote(noteToSave)
        }
    }

    fun savePersonNote(personId: String, text: String, date: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            val newNote = Note(
                date = date,
                personId = personId,
                text = text,
                userId = _currentUserId.value
            )
            repository.insertNote(newNote)
            onComplete()
        }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            repository.deleteNote(note)
        }
    }

    // --- Local Image Storing & Cloud Upload Handler ---
    private suspend fun saveImageLocallyAndUpload(uri: Uri): String {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            val fileName = "profile_${UUID.randomUUID()}.jpg"
            val file = File(context.filesDir, fileName)
            val outputStream = FileOutputStream(file)

            inputStream?.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }

            val localPath = Uri.fromFile(file).toString()

            // Try uploading to Firebase Storage if available
            if (repository.isFirebaseAvailable()) {
                try {
                    val storage = FirebaseStorage.getInstance()
                    val storageRef = storage.reference.child("images/${_currentUserId.value}/$fileName")
                    storageRef.putFile(Uri.fromFile(file)).await()
                    val downloadUrl = storageRef.downloadUrl.await()
                    return downloadUrl.toString()
                } catch (e: Exception) {
                    Log.w(TAG, "Firebase Storage upload failed, falling back to local storage path: ${e.message}")
                }
            }
            localPath
        } catch (e: Exception) {
            Log.e(TAG, "Error saving image: ${e.message}")
            ""
        }
    }

    // --- Firebase Auth Actions ---
    fun loginWithEmail(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        if (!repository.isFirebaseAvailable()) {
            // Fallback to local offline session with the given email for seamless testing
            _currentUserId.value = "local_" + email.replace("@", "_").replace(".", "_")
            _currentUserEmail.value = email
            _isUserLoggedIn.value = true
            onResult(true, null)
            return
        }

        viewModelScope.launch {
            try {
                val auth = FirebaseAuth.getInstance()
                auth.signInWithEmailAndPassword(email, password).await()
                checkAuthState()
                onResult(true, null)
            } catch (e: Exception) {
                onResult(false, translateAuthError(e.message))
            }
        }
    }

    fun registerWithEmail(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        if (!repository.isFirebaseAvailable()) {
            // Fallback to local offline session with the given email for seamless testing
            _currentUserId.value = "local_" + email.replace("@", "_").replace(".", "_")
            _currentUserEmail.value = email
            _isUserLoggedIn.value = true
            onResult(true, null)
            return
        }

        viewModelScope.launch {
            try {
                val auth = FirebaseAuth.getInstance()
                auth.createUserWithEmailAndPassword(email, password).await()
                checkAuthState()
                onResult(true, null)
            } catch (e: Exception) {
                onResult(false, translateAuthError(e.message))
            }
        }
    }

    fun loginLocally() {
        _currentUserId.value = "local_user"
        _currentUserEmail.value = null
        _isUserLoggedIn.value = false
    }

    fun logout() {
        if (repository.isFirebaseAvailable()) {
            try {
                FirebaseAuth.getInstance().signOut()
            } catch (e: Exception) {
                Log.e(TAG, "Error signing out from Firebase: ${e.message}")
            }
        }
        _currentUserId.value = "local_user"
        _currentUserEmail.value = null
        _isUserLoggedIn.value = false
    }

    // --- Data Cloud Sync Trigger ---
    fun syncData() {
        val userId = _currentUserId.value
        if (userId == "local_user") {
            _syncState.value = SyncStatus.Error("برای همگام‌سازی ابری ابتدا باید وارد حساب کاربری خود شوید.")
            return
        }

        _syncState.value = SyncStatus.Syncing
        viewModelScope.launch {
            repository.syncWithCloud(userId) { success ->
                if (success) {
                    _syncState.value = SyncStatus.Success
                } else {
                    _syncState.value = SyncStatus.Error("خطا در اتصال به فایربیس یا نبود فایل تنظیمات.")
                }
            }
        }
    }

    fun clearSyncState() {
        _syncState.value = SyncStatus.Idle
    }

    private fun translateAuthError(message: String?): String {
        if (message == null) return "خطای نامشخص"
        return when {
            message.contains("email address is badly formatted") -> "فرمت ایمیل وارد شده نادرست است."
            message.contains("already in use") -> "این ایمیل قبلاً ثبت نام شده است."
            message.contains("wrong-password") || message.contains("password is invalid") -> "رمز عبور نادرست است."
            message.contains("no user record") || message.contains("user-not-found") -> "کاربری با این مشخصات یافت نشد."
            message.contains("weak-password") -> "رمز عبور انتخابی بسیار ضعیف است (باید حداقل ۶ کاراکتر باشد)."
            message.contains("network-request-failed") -> "خطا در اتصال شبکه. لطفاً اینترنت خود را بررسی کنید."
            else -> "خطایی رخ داد: $message"
        }
    }
}

sealed interface SyncStatus {
    object Idle : SyncStatus
    object Syncing : SyncStatus
    object Success : SyncStatus
    data class Error(val message: String) : SyncStatus
}
