package com.bignerdranch.android.criminalintent

import android.content.Intent
import android.os.Bundle
import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import androidx.fragment.app.Fragment
import java.util.Date
import java.util.UUID

private const val LIST_DATE_FORMAT = "EEE, dd MMM yyyy"
private const val KEY_SELECTED_ID = "selected_crime_id"

class CrimeListFragment : Fragment() {

    private lateinit var preferences: CrimePreferences
    private lateinit var categories: Array<String>

    private var crimes: List<Crime> = emptyList()
    private var selectedId: UUID? = null

    private lateinit var detailsTextView: TextView
    private lateinit var crimeListView: ListView
    private lateinit var addButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preferences = CrimePreferences(requireContext())
        categories = resources.getStringArray(R.array.crime_categories)

        val idString = savedInstanceState?.getString(KEY_SELECTED_ID)
            ?: requireActivity().intent.getStringExtra(CrimeListActivity.EXTRA_CRIME_ID)

        if (idString != null) {
            selectedId = UUID.fromString(idString)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_crime_list, container, false)

        detailsTextView = view.findViewById(R.id.crime_details)
        crimeListView = view.findViewById(R.id.crime_list_view)
        addButton = view.findViewById(R.id.add_crime_button)

        crimeListView.setOnItemClickListener { _, _, position, _ ->
            if (position in crimes.indices) {
                selectedId = crimes[position].id
                showDetails(crimes[position])
            }
        }

        addButton.setOnClickListener {
            val intent = Intent(requireContext(), MainActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            requireActivity().finish()
        }

        return view
    }

    override fun onResume() {
        super.onResume()
        updateUI()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_SELECTED_ID, selectedId?.toString())
    }

    private fun updateUI() {
        crimes = preferences.loadAll()

        val rows = crimes.map { crime ->
            getString(
                R.string.crime_list_row,
                crime.suspect,
                crime.title,
                categories.getOrElse(crime.category) { "" },
                formatDate(crime.date)
            )
        }

        crimeListView.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_list_item_1,
            rows
        )

        val selected = crimes.find { it.id == selectedId } ?: crimes.lastOrNull()

        if (selected != null) {
            showDetails(selected)
        } else {
            detailsTextView.setText(R.string.no_records)
        }
    }

    private fun showDetails(crime: Crime) {
        val solved = if (crime.isSolved) {
            getString(R.string.crime_report_solved)
        } else {
            getString(R.string.crime_report_unsolved)
        }

        val phone = if (crime.phone.isNotBlank()) {
            crime.phone
        } else {
            getString(R.string.phone_not_specified)
        }

        detailsTextView.text = getString(
            R.string.crime_details_format,
            crime.suspect,
            phone,
            crime.title,
            categories.getOrElse(crime.category) { "" },
            formatDate(crime.date),
            solved
        )
    }

    private fun formatDate(date: Date): String {
        return DateFormat.format(LIST_DATE_FORMAT, date).toString()
    }
}