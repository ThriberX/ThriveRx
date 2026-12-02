package com.thriber.thriverx.PatientData

import com.thriber.thriverx.constants.Pincode_Url
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

sealed interface PincodeResult {
    data class Found(val city: String, val state: String) : PincodeResult
    data object NotFound : PincodeResult
    data class Failure(val message: String?) : PincodeResult
}

object PincodeService {

    /** Looks up district/state for a 6-digit pincode. Safe to cancel. */
    suspend fun lookup(pincode: String): PincodeResult = withContext(Dispatchers.IO) {
        try {
            val connection = (URL("$Pincode_Url$pincode").openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
            }
            val body = try {
                connection.inputStream.bufferedReader().use { it.readText() }
            } finally {
                connection.disconnect()
            }

            val root = JSONArray(body).getJSONObject(0)
            if (root.optString("Status") != "Success") return@withContext PincodeResult.NotFound

            val offices = root.optJSONArray("PostOffice")
            if (offices == null || offices.length() == 0) return@withContext PincodeResult.NotFound

            val first = offices.getJSONObject(0)
            PincodeResult.Found(
                city = first.getString("District"),
                state = first.getString("State")
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            PincodeResult.Failure(e.message)
        }
    }
}
