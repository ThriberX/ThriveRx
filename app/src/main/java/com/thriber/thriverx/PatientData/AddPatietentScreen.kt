package com.thriber.thriverx.PatientData

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thriber.thriverx.R
import com.thriber.thriverx.user_creation.bounceClick

private val NavyBackground = Color(0xFF0F192E)
private val ErrorOnNavy = Color(0xFFFF8A80)
private val genderOptions = listOf("M", "F")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPatientScreen(
    viewModel: AddPatientViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val form by viewModel.form.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val currentOnSaved by rememberUpdatedState(onSaved)

    var genderExpanded by remember { mutableStateOf(false) }
    // onFocusChanged also fires once on first composition; only treat "lost focus" as real
    // after the field has actually been focused.
    var nameHadFocus by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is AddPatientEvent.Saved -> {
                    val message = if (event.syncedToCloud) {
                        "Patient added"
                    } else {
                        "Saved on this device. It will sync when you're back online."
                    }
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                    currentOnSaved()
                }
                is AddPatientEvent.Failed ->
                    Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    // Fields sit on a white container; labels/supporting text sit on the navy background.
    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White,
        errorContainerColor = Color.White,
        focusedTextColor = Color.Black,
        unfocusedTextColor = Color.Black,
        errorTextColor = Color.Black,
        focusedSupportingTextColor = Color.White.copy(alpha = 0.7f),
        unfocusedSupportingTextColor = Color.White.copy(alpha = 0.7f),
        errorSupportingTextColor = ErrorOnNavy
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyBackground)
            .imePadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(
                text = "Add Patient Details",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp)
            )
            Image(
                painter = painterResource(id = R.drawable.thriverlogo),
                contentDescription = null,
                modifier = Modifier.size(48.dp)
            )
        }

        // Form
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val showNameError = (form.nameTouched || form.showErrors) && !form.nameValid
            OutlinedTextField(
                value = form.name,
                onValueChange = viewModel::onNameChange,
                label = { Text("Name") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                isError = showNameError,
                supportingText = {
                    if (showNameError) Text("Enter a valid name, e.g. Ravi Kumar")
                },
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused) {
                            nameHadFocus = true
                        } else if (nameHadFocus) {
                            viewModel.onNameFocusLost()
                        }
                    }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = form.age,
                    onValueChange = viewModel::onAgeChange,
                    label = { Text("Age") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    isError = form.showErrors && !form.ageValid,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )

                ExposedDropdownMenuBox(
                    expanded = genderExpanded,
                    onExpandedChange = { genderExpanded = !genderExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = form.gender,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Gender") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = genderExpanded)
                        },
                        colors = fieldColors,
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = genderExpanded,
                        onDismissRequest = { genderExpanded = false }
                    ) {
                        genderOptions.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    viewModel.onGenderChange(option)
                                    genderExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = form.address,
                onValueChange = viewModel::onAddressChange,
                label = { Text("Address") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next
                ),
                isError = form.showErrors && !form.addressValid,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            val pincodeMessage = form.pincodeError
            val pincodeFormatError = form.showErrors && !form.pincodeFormatValid
            OutlinedTextField(
                value = form.pincode,
                onValueChange = viewModel::onPincodeChange,
                label = { Text("Pincode") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                isError = pincodeMessage != null || pincodeFormatError,
                supportingText = {
                    when {
                        pincodeMessage != null -> Text(pincodeMessage)
                        pincodeFormatError -> Text("Pincode must be 6 digits")
                        form.isLookingUpPincode -> Text("Looking up city and state…")
                    }
                },
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = form.city,
                    onValueChange = viewModel::onCityChange,
                    label = { Text("City") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = form.state,
                    onValueChange = viewModel::onStateChange,
                    label = { Text("State") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
            }

            val showPhoneError = form.showErrors && !form.phoneValid
            OutlinedTextField(
                value = form.phone,
                onValueChange = viewModel::onPhoneChange,
                label = { Text("Phone number") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Done
                ),
                isError = showPhoneError,
                supportingText = {
                    if (showPhoneError) Text("Enter a 10-digit phone number")
                },
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onBack,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black
                ),
                modifier = Modifier
                    .bounceClick()
                    .weight(1f)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = viewModel::submit,
                enabled = !form.isSaving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFB5F6FF),
                    contentColor = Color.Black
                ),
                modifier = Modifier
                    .bounceClick()
                    .weight(1f)
            ) {
                Text(if (form.isSaving) "Saving…" else "Add")
            }
        }
    }
}