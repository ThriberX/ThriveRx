package com.thriber.thriverx


import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.lifecycleScope
import com.thriber.thriverx.FirebaseClass.FirebaseDao
import com.thriber.thriverx.PatientData.PatientNavHost
import com.thriber.thriverx.user_creation.navigation.RegistrationNavHost
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SPLASH_DELAY_MS = 1_500L

// The patient screens draw white text straight onto the window background, which used to come from
// PreviewActivity's theme. Set this to that same colour (look at PreviewActivity's theme in themes.xml).
private val PatientScreenBackground = Color(0xFF081120)

/**
 * Single entry point of the app:
 *   not signed in -> RegistrationNavHost (intro / login / signup / reset)
 *   signed in     -> PatientNavHost      (patient list / add patient)
 * PreviewActivity is no longer part of the flow.
 */
class SplashScreen : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (savedInstanceState == null) {
            // Fresh launch: show the XML splash for a moment, then switch to Compose.
            setContentView(R.layout.activity_splash_screen)
            lifecycleScope.launch {
                delay(2)
                showApp()
            }
        } else {
            // Rotation / process restore: don't replay the splash.
            showApp()
        }
    }

    private fun showApp() {
        setContent {
            MaterialTheme {
                var isSignedIn by rememberSaveable {
                    mutableStateOf(FirebaseDao().UserId().isNotEmpty())
                }

                if (isSignedIn) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(PatientScreenBackground)
                            .systemBarsPadding()
                    ) {
                        PatientNavHost(
                            onTakePictureClick = { patientId -> openPatientDetails(patientId) },
                            onLoggedOut = ::restartAfterLogout
                        )
                    }
                } else {
                    RegistrationNavHost(onAuthenticated = { isSignedIn = true })
                }
            }
        }
    }

    private fun openPatientDetails(patientId: String) {
        // TODO: paste the body of your old onTakePictureClick lambda from PreviewActivity here.
        // It most likely started another screen with the patient id, e.g.:
        // startActivity(Intent(this, YourNextActivity::class.java).putExtra("patientId", patientId))
    }

    /**
     * Restart instead of switching in place, so no ViewModel from the previous account (and the
     * patient list it holds in memory) survives into the next login on a shared device.
     */
    private fun restartAfterLogout() {
        startActivity(Intent(this, SplashScreen::class.java))
        finish()
    }
}