package com.thriber.thriverx.PatientData

import androidx.room.withTransaction
import com.thriber.thriverx.FirebaseClass.DataInterface.DataInterface
import com.thriber.thriverx.PatientItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Offline-first access to patients.
 *  - The UI only ever reads from Room (observePatients).
 *  - refresh() pulls the full list from Firestore and replaces the synced rows.
 *  - addPatient() writes to Room first, then uploads; if the upload fails the row stays
 *    isSynced = false and is retried on the next refresh().
 */
class PatientRepository(
    private val database: AppDatabase,
    private val remote: DataInterface
) {
    private val dao = database.patientDao()

    fun observePatients(
        ownerId: String,
        query: String,
        startDate: String?,
        endDate: String?
    ): Flow<List<PatientItem>> =
        dao.observePatients(ownerId, buildSearchKey(query), startDate, endDate)
            .map { rows -> rows.map { it.toItem() } }

    /** Throws if the network/Firestore call fails; cached rows stay untouched in that case. */
    suspend fun refresh(ownerId: String) {
        pushPending(ownerId)

        // Same call the old screen made on start-up (empty text = everything).
        val remotePatients = withContext(Dispatchers.IO) { remote.fetchPatient("") }
        val rows = remotePatients
            .filter { it.id.isNotBlank() }
            .map { it.toEntity(ownerId, isSynced = true) }

        database.withTransaction {
            dao.deleteSynced(ownerId)
            dao.upsertAll(rows)
        }
    }

    /** @return true if the record was also uploaded, false if it is only stored locally for now. */
    suspend fun addPatient(ownerId: String, patient: PatientItem): Boolean {
        dao.upsert(patient.toEntity(ownerId, isSynced = false))
        return push(patient)
    }

    /** Call on logout so patient data does not stay on the device. */
    suspend fun clearLocalData(ownerId: String) = dao.deleteAll(ownerId)

    private suspend fun pushPending(ownerId: String) {
        dao.getUnsynced(ownerId).forEach { push(it.toItem()) }
    }

    private suspend fun push(patient: PatientItem): Boolean =
        try {
            withContext(Dispatchers.IO) { remote.uploadPatientCredentials(patient, patient.id) }
            dao.markSynced(patient.id)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
}
