package com.thriber.thriverx.PatientData


import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.thriber.thriverx.PatientItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

// Letters with optional single separators (space . ' -), e.g. "Ravi Kumar", "Dr. A. P. Sharma".
private val NAME_REGEX = Regex("^[A-Za-z]+(?:[.' \\-]+[A-Za-z]+)*\\.?\$")

data class AddPatientFormState(
    val name: String = "",
    val age: String = "",
    val gender: String = "",
    val address: String = "",
    val pincode: String = "",
    val city: String = "",
    val state: String = "",
    val phone: String = "",
    val nameTouched: Boolean = false,
    val showErrors: Boolean = false,        // turns on after the first failed "Add" press
    val pincodeError: String? = null,
    val isLookingUpPincode: Boolean = false,
    val isSaving: Boolean = false
) {
    val nameValid: Boolean get() = NAME_REGEX.matches(name.trim())
    val ageValid: Boolean get() = age.toIntOrNull()?.let { it in 1..150 } == true
    val addressValid: Boolean get() = address.isNotBlank()
    val phoneValid: Boolean get() = phone.length == 10
    val pincodeFormatValid: Boolean get() = pincode.isEmpty() || pincode.length == 6

    val isValid: Boolean
        get() = nameValid && ageValid && addressValid && phoneValid && pincodeFormatValid
}

sealed interface AddPatientEvent {
    data class Saved(val syncedToCloud: Boolean) : AddPatientEvent
    data class Failed(val message: String) : AddPatientEvent
}

class AddPatientViewModel(
    private val repository: PatientRepository,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ViewModel() {

    private val _form = MutableStateFlow(AddPatientFormState())
    val form: StateFlow<AddPatientFormState> = _form.asStateFlow()

    private val _events = Channel<AddPatientEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var pincodeJob: Job? = null

    fun onNameChange(value: String) {
        if (value.length <= 60) _form.update { it.copy(name = value) }
    }

    fun onNameFocusLost() {
        _form.update { it.copy(nameTouched = true) }
    }

    fun onAgeChange(value: String) {
        if (value.length <= 3 && value.all { it.isDigit() }) _form.update { it.copy(age = value) }
    }

    fun onGenderChange(value: String) {
        _form.update { it.copy(gender = value) }
    }

    fun onAddressChange(value: String) {
        if (value.length < 200) _form.update { it.copy(address = value) }
    }

    fun onCityChange(value: String) {
        if (value.length <= 50 && value.isPlaceText()) _form.update { it.copy(city = value) }
    }

    fun onStateChange(value: String) {
        if (value.length <= 35 && value.isPlaceText()) _form.update { it.copy(state = value) }
    }

    fun onPhoneChange(value: String) {
        if (value.length <= 10 && value.all { it.isDigit() }) _form.update { it.copy(phone = value) }
    }

    /**
     * Looks the pincode up only once it has 6 digits, and cancels any lookup still running for a
     * previous value (the old code fired a request on every keystroke).
     */
    fun onPincodeChange(value: String) {
        if (value.length > 6 || !value.all { it.isDigit() }) return

        pincodeJob?.cancel()
        _form.update { it.copy(pincode = value, pincodeError = null, isLookingUpPincode = false) }
        if (value.length < 6) return

        pincodeJob = viewModelScope.launch {
            _form.update { it.copy(isLookingUpPincode = true) }
            when (val result = PincodeService.lookup(value)) {
                is PincodeResult.Found -> _form.update {
                    it.copy(city = result.city, state = result.state, isLookingUpPincode = false)
                }
                PincodeResult.NotFound -> _form.update {
                    it.copy(pincodeError = "Invalid pincode", isLookingUpPincode = false)
                }
                is PincodeResult.Failure -> _form.update {
                    it.copy(
                        pincodeError = "Couldn't look up pincode. Enter city and state manually.",
                        isLookingUpPincode = false
                    )
                }
            }
        }
    }

    fun submit() {
        val current = _form.value
        if (current.isSaving) return
        if (!current.isValid) {
            _form.update { it.copy(showErrors = true, nameTouched = true) }
            return
        }
        val ownerId = auth.currentUser?.uid
        if (ownerId == null) {
            viewModelScope.launch { _events.send(AddPatientEvent.Failed("You are signed out.")) }
            return
        }

        viewModelScope.launch {
            _form.update { it.copy(isSaving = true) }

            // "A"            -> first
            // "A B"          -> first + last
            // "A B C (D...)" -> first + middle (everything in between) + last
            val parts = current.name.trim().split(Regex("\\s+"))
            val patient = PatientItem(
                id = UUID.randomUUID().toString(),
                Name = parts.first(),
                MiddleName = if (parts.size > 2) parts.subList(1, parts.size - 1).joinToString(" ") else "",
                LastName = if (parts.size > 1) parts.last() else "",
                Age = current.age,
                Gender = current.gender,
                Address = current.address.trim(),
                city = current.city.trim(),
                pincode = current.pincode,
                state = current.state.trim(),
                phoneNumber = current.phone,
                formatiodate = LocalDate.now().format(DateTimeFormatter.ISO_DATE)
            )

            try {
                val synced = repository.addPatient(ownerId, patient)
                _events.send(AddPatientEvent.Saved(syncedToCloud = synced))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _form.update { it.copy(isSaving = false) }
                _events.send(AddPatientEvent.Failed("Couldn't save the patient. Please try again."))
            }
        }
    }
}

private fun String.isPlaceText(): Boolean =
    all { it.isLetter() || it == ' ' || it == '.' || it == '-' }
