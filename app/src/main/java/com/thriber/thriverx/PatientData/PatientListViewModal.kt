package com.thriber.thriverx.PatientData

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.thriber.thriverx.FirebaseClass.FirebaseDao
import com.thriber.thriverx.PatientItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.time.ZoneOffset

/** Inclusive yyyy-MM-dd range applied to the record creation date. */
data class DateRangeFilter(val start: String, val end: String)

data class PatientListUiState(
    val patients: List<PatientItem> = emptyList(),
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val userEmail: String = ""
)

/** One-off things the screen has to react to (navigation, dialogs, toasts). */
sealed interface PatientListEvent {
    data object NavigateToAddPatient : PatientListEvent
    data object EmailVerificationRequired : PatientListEvent
    data object LoggedOut : PatientListEvent
    data class Message(val text: String) : PatientListEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class PatientListViewModel(
    private val repository: PatientRepository,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firebaseDao: FirebaseDao = FirebaseDao()
) : ViewModel() {

    private val ownerId: String get() = auth.currentUser?.uid.orEmpty()
    private val userEmail: String = auth.currentUser?.email ?: "No User Logged In"

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _dateFilter = MutableStateFlow<DateRangeFilter?>(null)
    val dateFilter: StateFlow<DateRangeFilter?> = _dateFilter.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    private val _errorMessage = MutableStateFlow<String?>(null)

    private val _events = Channel<PatientListEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    // Room re-runs this query whenever the table, the search text or the date filter changes.
    private val patientsFlow = combine(_searchQuery, _dateFilter) { query, dates -> query to dates }
        .flatMapLatest { (query, dates) ->
            repository.observePatients(ownerId, query, dates?.start, dates?.end)
        }

    val uiState: StateFlow<PatientListUiState> =
        combine(patientsFlow, _isRefreshing, _errorMessage) { patients, refreshing, error ->
            PatientListUiState(
                patients = patients,
                isRefreshing = refreshing,
                errorMessage = error,
                userEmail = userEmail
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PatientListUiState(userEmail = userEmail)
        )

    init {
        refresh()
    }

    fun onSearchQueryChange(text: String) {
        _searchQuery.value = text
    }

    fun onDateRangeSelected(startMillis: Long, endMillis: Long) {
        _dateFilter.value = DateRangeFilter(startMillis.toUtcIsoDate(), endMillis.toUtcIsoDate())
    }

    fun clearDateFilter() {
        _dateFilter.value = null
    }

    fun refresh() {
        val owner = ownerId
        if (owner.isEmpty() || _isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            _errorMessage.value = null
            try {
                repository.refresh(owner)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = "Couldn't refresh, showing saved records."
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    /** Reloads the Firebase user first so a just-verified email is picked up, then decides. */
    fun onAddPatientClicked() {
        viewModelScope.launch {
            val user = auth.currentUser ?: return@launch
            try {
                user.reload().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Offline: fall back to the cached verification flag.
            }
            if (auth.currentUser?.isEmailVerified == true) {
                _events.send(PatientListEvent.NavigateToAddPatient)
            } else {
                _events.send(PatientListEvent.EmailVerificationRequired)
            }
        }
    }

    fun sendVerificationEmail() {
        viewModelScope.launch {
            val user = auth.currentUser
            if (user == null || user.isEmailVerified) return@launch
            try {
                user.sendEmailVerification().await()
                _events.send(PatientListEvent.Message("Verification email sent!"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.send(PatientListEvent.Message("Failed to send email. Try again."))
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            val owner = ownerId
            if (owner.isNotEmpty()) {
                try {
                    repository.clearLocalData(owner)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Don't block logout if the local wipe fails.
                }
            }
            firebaseDao.sigout()
            _events.send(PatientListEvent.LoggedOut)
        }
    }
}

// The Material date picker returns UTC-midnight millis, so format in UTC to avoid off-by-one days.
private fun Long.toUtcIsoDate(): String =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate().toString()
