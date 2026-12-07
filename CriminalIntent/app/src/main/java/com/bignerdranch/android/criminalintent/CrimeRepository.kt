
package com.bignerdranch.android.criminalintent

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import java.io.File
import java.util.Date

class CrimeRepository(context: Context) {

    private val preferences: SharedPreferences =
        context.getSharedPreferences("crimes", Context.MODE_PRIVATE)

    private val photoDirectory = File(context.filesDir, "crime_photos")

    private val crimes = MutableLiveData<List<Crime>>()

    init {
        photoDirectory.mkdirs()
        loadCrimes()
    }

    private fun loadCrimes() {
        val ids = preferences.getString("crime_ids", "") ?: ""
        val crimeList = mutableListOf<Crime>()

        if (ids.isNotEmpty()) {
            for (idString in ids.split(",")) {
                val id = idString.toIntOrNull() ?: continue

                val crime = Crime(
                    id = id,
                    title = preferences.getString("${id}_title", "") ?: "",
                    date = Date(preferences.getLong("${id}_date", 0)),
                    isSolved = preferences.getBoolean("${id}_solved", false),
                    suspect = preferences.getString("${id}_suspect", "") ?: "",
                    photoFileName = preferences.getString("${id}_photo", null)
                )

                crimeList.add(crime)
            }
        }

        crimes.value = crimeList
    }

    fun getCrimes(): LiveData<List<Crime>> = crimes

    fun getCrime(id: Int): Crime? {
        return crimes.value?.find { it.id == id }
    }

    fun addCrime(crime: Crime): Int {
        val id = preferences.getInt("next_id", 1)
        crime.id = id

        val ids = preferences.getString("crime_ids", "") ?: ""
        val newIds = if (ids.isEmpty()) id.toString() else "$ids,$id"

        preferences.edit()
            .putInt("next_id", id + 1)
            .putString("crime_ids", newIds)
            .apply()

        saveCrime(crime)
        return id
    }

    fun updateCrime(crime: Crime) {
        saveCrime(crime)
    }

    private fun saveCrime(crime: Crime) {
        preferences.edit()
            .putString("${crime.id}_title", crime.title)
            .putLong("${crime.id}_date", crime.date.time)
            .putBoolean("${crime.id}_solved", crime.isSolved)
            .putString("${crime.id}_suspect", crime.suspect)
            .putString("${crime.id}_photo", crime.photoFileName)
            .apply()

        loadCrimes()
    }

    fun getPhotoFile(crime: Crime): File {
        return File(
            photoDirectory,
            crime.photoFileName ?: "IMG_${crime.id}.jpg"
        )
    }

    companion object {
        private var INSTANCE: CrimeRepository? = null

        fun initialize(context: Context) {
            if (INSTANCE == null) {
                INSTANCE = CrimeRepository(context.applicationContext)
            }
        }

        fun get(context: Context): CrimeRepository {
            if (INSTANCE == null) {
                initialize(context)
            }
            return INSTANCE!!
        }
    }
}
