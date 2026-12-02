package com.thriber.thriverx.PatientData


import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DisplayMode
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.SearchBar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thriber.thriverx.PatientItem
import com.thriber.thriverx.R
import com.thriber.thriverx.user_creation.bounceClick
import com.thriber.thriverx.user_creation.ui.theme.bg_colour_patient
import kotlinx.coroutines.launch
import java.time.LocalDate

private val CardBackground = Color(0xFF0F192E)
private val DangerRed = Color(0xFFFF5555)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientListScreen(
    viewModel: PatientListViewModel,
    onAddPatient: () -> Unit,
    onPatientClick: (patientId: String) -> Unit,
    onLoggedOut: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val dateFilter by viewModel.dateFilter.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val currentOnAddPatient by rememberUpdatedState(onAddPatient)
    val currentOnLoggedOut by rememberUpdatedState(onLoggedOut)

    // Pure UI state (which dialog is open) stays in the screen; everything else is in the ViewModel.
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var showVerifyDialog by rememberSaveable { mutableStateOf(false) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var searchActive by rememberSaveable { mutableStateOf(false) }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                PatientListEvent.NavigateToAddPatient -> currentOnAddPatient()
                PatientListEvent.EmailVerificationRequired -> showVerifyDialog = true
                PatientListEvent.LoggedOut -> currentOnLoggedOut()
                is PatientListEvent.Message ->
                    Toast.makeText(context, event.text, Toast.LENGTH_SHORT).show()
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(16.dp)
                ) {
                    Text(
                        text = uiState.userEmail,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(top = 32.dp)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Button(
                        onClick = { showLogoutDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .bounceClick()
                            .fillMaxWidth()
                            .padding(8.dp)
                    ) {
                        Text("Log Out", color = Color.White)
                    }
                }
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    scope.launch {
                        if (drawerState.isOpen) drawerState.close() else drawerState.open()
                    }
                }) {
                    Icon(Icons.Default.Menu, contentDescription = "Menu", tint = Color.White)
                }
                Text(
                    text = "RECORDS",
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .weight(1f),
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                IconButton(onClick = viewModel::refresh) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                }
            }

            if (uiState.isRefreshing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            // Search + add
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bg_colour_patient)
                    .padding(3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.55f)
                        .height(70.dp)
                ) {
                    SearchBar(
                        query = query,
                        onQueryChange = viewModel::onSearchQueryChange,
                        onSearch = { searchActive = false },
                        active = searchActive,
                        onActiveChange = { searchActive = it },
                        placeholder = { Text("Search patient") },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = "Search")
                        },
                        trailingIcon = {
                            if (searchActive || query.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    modifier = Modifier.clickable {
                                        if (query.isNotEmpty()) {
                                            viewModel.onSearchQueryChange("")
                                        } else {
                                            searchActive = false
                                        }
                                    }
                                )
                            }
                        }
                    ) {
                        // Results are shown in the list below; nothing extra to render here.
                    }
                }

                Button(
                    onClick = viewModel::onAddPatientClicked,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .bounceClick()
                        .padding(8.dp)
                        .weight(0.30f)
                        .graphicsLayer {
                            shadowElevation = 8.dp.toPx()
                            shape = RoundedCornerShape(15.dp)
                            clip = true
                        }
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color(0xFFA9F700), Color(0xFF8EBB00))
                            ),
                            shape = RoundedCornerShape(15.dp)
                        )
                ) {
                    Text("Add Patient", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }

            // Date filter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                val activeFilter = dateFilter
                Button(
                    onClick = { showDatePicker = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .bounceClick()
                        .padding(10.dp)
                ) {
                    if (activeFilter != null) {
                        Text(
                            text = "${activeFilter.start} to ${activeFilter.end}",
                            color = Color.Gray
                        )
                        IconButton(onClick = viewModel::clearDateFilter) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                tint = Color.Black,
                                contentDescription = "Clear dates"
                            )
                        }
                    } else {
                        Text(
                            text = "SELECT DATE",
                            color = Color.Gray,
                            modifier = Modifier.padding(3.dp)
                        )
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            tint = Color.Black,
                            contentDescription = "Select dates"
                        )
                    }
                }
            }

            uiState.errorMessage?.let { message ->
                Text(
                    text = message,
                    color = Color(0xFFFF8A80),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // List
            Box(modifier = Modifier.fillMaxSize()) {
                if (uiState.patients.isEmpty() && !uiState.isRefreshing) {
                    Text(
                        text = "No patients found",
                        color = Color.Gray,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                ) {
                    items(uiState.patients, key = { it.id }) { patient ->
                        PatientRow(patient = patient, onClick = { onPatientClick(patient.id) })
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        DateRangeDialog(
            onDismiss = { showDatePicker = false },
            onConfirm = { start, end ->
                viewModel.onDateRangeSelected(start, end)
                showDatePicker = false
            }
        )
    }

    if (showLogoutDialog) {
        ConfirmDialog(
            title = "Logout",
            message = "Do you want to logout?",
            confirmText = "Yes, Logout",
            onConfirm = {
                showLogoutDialog = false
                viewModel.logout()
            },
            onDismiss = { showLogoutDialog = false }
        )
    }

    if (showVerifyDialog) {
        ConfirmDialog(
            title = "Email verification",
            message = "Your email isn't verified yet. Check your inbox for the verification mail, " +
                    "or tap the button to send it again. Then tap Add Patient once more.",
            confirmText = "Send verification email",
            onConfirm = viewModel::sendVerificationEmail,
            onDismiss = { showVerifyDialog = false }
        )
    }
}

@Composable
private fun PatientRow(patient: PatientItem, onClick: () -> Unit) {
    val fullName = listOf(patient.Name, patient.MiddleName, patient.LastName)
        .filter { it.isNotBlank() }
        .joinToString(" ")

    Column(
        modifier = Modifier
            .padding(2.dp)
            .fillMaxWidth()
            .background(CardBackground)
            .clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(8.dp)) {
            Image(
                painter = painterResource(id = R.drawable.group_),
                contentDescription = null,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Row {
                    Text(
                        text = fullName,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Text(
                        text = "| ${patient.Age} Years",
                        color = Color.Gray,
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp)
                    )
                    Text(text = "| ${patient.Gender}", color = Color.Gray)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = patient.phoneNumber, color = Color.White)
            }
        }

    }
}




@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Image(
                painter = painterResource(id = R.drawable.thriverlogo),
                contentDescription = null,
                modifier = Modifier.size(60.dp)
            )
        },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
            ) {
                Text(confirmText, color = Color.White)
            }
        },
        dismissButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Gray,
                    contentColor = Color.Black
                )
            ) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateRangeDialog(
    onDismiss: () -> Unit,
    onConfirm: (startMillis: Long, endMillis: Long) -> Unit
) {
    // The old code hard-coded 2024..2025, which blocks every date after 2025.
    val lastYear = remember { LocalDate.now().year }
    val pickerState = rememberDateRangePickerState(
        yearRange = 2024..lastYear,
        initialDisplayMode = DisplayMode.Input
    )
    val start = pickerState.selectedStartDateMillis
    val end = pickerState.selectedEndDateMillis

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = start != null && end != null,
                onClick = { if (start != null && end != null) onConfirm(start, end) }
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    ) {
        DateRangePicker(
            state = pickerState,
            title = {
                Text(
                    text = "Record formation date",
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                )
            }
        )
    }
}
