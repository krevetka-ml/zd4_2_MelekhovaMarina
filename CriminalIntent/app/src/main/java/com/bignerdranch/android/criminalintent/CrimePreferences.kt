package com.bignerdranch.android.criminalintent

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date
import java.util.UUID

private const val PREFS_FILE = "criminalintent_crimes"
private const val KEY_LIST = "crimes_json"

class CrimePreferences(context: Context) {

    private val sharedPrefs =
        context.getSharedPreferences(PREFS_FILE, Context.MODE_PRIVATE)

    fun loadAll(): MutableList<Crime> {
        val crimes = mutableListOf<Crime>()
        val text = sharedPrefs.getString(KEY_LIST, null) ?: return crimes
        val jsonArray = JSONArray(text)

        for (index in 0 until jsonArray.length()) {
            val row = jsonArray.getJSONObject(index)
            crimes.add(
                Crime(
                    id = UUID.fromString(row.getString("id")),
                    title = row.optString("title", ""),
                    date = Date(row.optLong("date", System.currentTimeMillis())),
                    isSolved = row.optBoolean("solved", false),
                    suspect = row.optString("suspect", ""),
                    phone = row.optString("phone", ""),
                    category = row.optInt("category", 0)
                )
            )
        }
        return crimes
    }

    fun findById(id: UUID): Crime? {
        return loadAll().find { it.id == id }
    }

    fun saveCrime(crime: Crime) {
        val crimes = loadAll()
        val index = crimes.indexOfFirst { it.id == crime.id }

        if (index >= 0) {
            crimes[index] = crime
        } else {
            crimes.add(crime)
        }

        val jsonArray = JSONArray()
        for (item in crimes) {
            val row = JSONObject()
            row.put("id", item.id.toString())
            row.put("title", item.title)
            row.put("date", item.date.time)
            row.put("solved", item.isSolved)
            row.put("suspect", item.suspect)
            row.put("phone", item.phone)
            row.put("category", item.category)
            jsonArray.put(row)
        }

        sharedPrefs.edit().putString(KEY_LIST, jsonArray.toString()).apply()
    }
}