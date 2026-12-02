package com.thriber.thriverx.PatientData


import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.thriber.thriverx.PatientItem

/**
 * Local (Room) copy of a patient record. Firestore stays the source of truth; this table is the
 * offline cache the UI reads from.
 *
 * ownerId  : Firebase uid of the hospital account that owns the record, so two accounts that use
 *            the same phone never see each other's patients.
 * searchKey: lower-cased full name with all whitespace removed (same matching rule the old
 *            in-memory filter used).
 * isSynced : false while the record exists only on this device (not yet uploaded).
 */
@Entity(
    tableName = "patients",
    indices = [Index(value = ["ownerId"]), Index(value = ["formationDate"])]
)
data class PatientEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val firstName: String,
    val searchKey: String,
    val age: String,
    val gender: String,
    val address: String,
    val city: String,
    val pincode: String,
    val state: String,
    val phoneNumber: String,
    val formationDate: String,
    val isSynced: Boolean
)

fun PatientEntity.toItem(): PatientItem = PatientItem(
    id = id,
    Name = firstName,
    Age = age,
    Gender = gender,
    Address = address,
    city = city,
    pincode = pincode,
    state = state,
    phoneNumber = phoneNumber,
    formatiodate = formationDate
)

fun PatientItem.toEntity(ownerId: String, isSynced: Boolean): PatientEntity = PatientEntity(
    id = id,
    ownerId = ownerId,
    firstName = Name,
    searchKey = buildSearchKey(Name),
    age = Age,
    gender = Gender,
    address = Address,
    city = city,
    pincode = pincode,
    state = state,
    phoneNumber = phoneNumber,
    formationDate = formatiodate,
    isSynced = isSynced
)

/** "Ravi  Kumar" -> "ravikumar" */
internal fun buildSearchKey(vararg parts: String): String =
    parts.joinToString("").filterNot { it.isWhitespace() }.lowercase()
