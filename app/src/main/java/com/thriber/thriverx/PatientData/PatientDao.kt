package com.thriber.thriverx.PatientData

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PatientDao {

    /**
     * Single query for the list screen. Search and date filters are applied here, so the UI never
     * has to keep a "copy of the original list" to undo a filter.
     *
     * query     : already normalised (lower-case, no whitespace); '' means "no search".
     * startDate / endDate : inclusive yyyy-MM-dd strings, or null for "no limit".
     */
    @Query(
        """
        SELECT * FROM patients
        WHERE ownerId = :ownerId
          AND (:query = '' OR instr(searchKey, :query) > 0)
          AND (:startDate IS NULL OR formationDate >= :startDate)
          AND (:endDate IS NULL OR formationDate <= :endDate)
        ORDER BY formationDate DESC, firstName COLLATE NOCASE ASC
        """
    )
    fun observePatients(
        ownerId: String,
        query: String,
        startDate: String?,
        endDate: String?
    ): Flow<List<PatientEntity>>

    @Query("SELECT * FROM patients WHERE ownerId = :ownerId AND isSynced = 0")
    suspend fun getUnsynced(ownerId: String): List<PatientEntity>

    @Upsert
    suspend fun upsert(patient: PatientEntity)

    @Upsert
    suspend fun upsertAll(patients: List<PatientEntity>)

    @Query("UPDATE patients SET isSynced = 1 WHERE id = :id")
    suspend fun markSynced(id: String)

    /** Used before re-importing the remote list. Rows that were never uploaded are kept. */
    @Query("DELETE FROM patients WHERE ownerId = :ownerId AND isSynced = 1")
    suspend fun deleteSynced(ownerId: String)

    @Query("DELETE FROM patients WHERE ownerId = :ownerId")
    suspend fun deleteAll(ownerId: String)
}
