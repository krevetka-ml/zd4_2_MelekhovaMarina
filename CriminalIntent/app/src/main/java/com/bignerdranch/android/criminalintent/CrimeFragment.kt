package com.bignerdranch.android.criminalintent

import android.Manifest
import android.app.Activity
import android.app.DatePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.text.Editable
import android.text.TextWatcher
import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.UUID

private const val DATE_FORMAT = "EEE, dd MMM yyyy"

private const val KEY_ID = "crime_id"
private const val KEY_TITLE = "crime_title"
private const val KEY_DATE = "crime_date"
private const val KEY_SOLVED = "crime_solved"
private const val KEY_SUSPECT = "crime_suspect"
private const val KEY_PHONE = "crime_phone"
private const val KEY_CATEGORY = "crime_category"

@Suppress("DEPRECATION")
class CrimeFragment : Fragment() {

    private lateinit var preferences: CrimePreferences
    private lateinit var crime: Crime

    private lateinit var titleField: EditText
    private lateinit var dateButton: Button
    private lateinit var solvedCheckBox: CheckBox
    private lateinit var categorySpinner: Spinner
    private lateinit var suspectButton: Button
    private lateinit var callButton: Button
    private lateinit var reportButton: Button
    private lateinit var showListButton: Button

    private val pickContact =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val contactUri = result.data?.data
            if (result.resultCode == Activity.RESULT_OK && contactUri != null) {
                setSuspect(contactUri)
            }
        }

    private val contactsPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                showMessage(R.string.permission_denied)
            }
            pickContact.launch(createPickContactIntent())
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preferences = CrimePreferences(requireContext())

        crime = if (savedInstanceState != null) {
            restoreCrime(savedInstanceState)
        } else {
            Crime()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_crime, container, false)

        titleField = view.findViewById(R.id.crime_title)
        dateButton = view.findViewById(R.id.crime_date)
        solvedCheckBox = view.findViewById(R.id.crime_solved)
        categorySpinner = view.findViewById(R.id.crime_category)
        suspectButton = view.findViewById(R.id.crime_suspect)
        callButton = view.findViewById(R.id.crime_call)
        reportButton = view.findViewById(R.id.crime_report)
        showListButton = view.findViewById(R.id.crime_show_list)

        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val spinnerAdapter = ArrayAdapter.createFromResource(
            requireContext(),
            R.array.crime_categories,
            android.R.layout.simple_spinner_item
        )
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        categorySpinner.adapter = spinnerAdapter
        categorySpinner.setSelection(crime.category)

        titleField.setText(crime.title)
        solvedCheckBox.isChecked = crime.isSolved
        dateButton.text = formatDate(crime.date)
        updateSuspectButton()

        val titleWatcher = object : TextWatcher {

            override fun beforeTextChanged(
                sequence: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) {
            }

            override fun onTextChanged(
                sequence: CharSequence?,
                start: Int,
                before: Int,
                count: Int
            ) {
                crime.title = sequence.toString()
            }

            override fun afterTextChanged(sequence: Editable?) {
            }
        }

        titleField.addTextChangedListener(titleWatcher)

        solvedCheckBox.setOnCheckedChangeListener { _, isChecked ->
            crime.isSolved = isChecked
        }

        categorySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {

            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                crime.category = position
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
            }
        }

        dateButton.setOnClickListener {
            val calendar = Calendar.getInstance()
            calendar.time = crime.date

            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->
                    crime.date = GregorianCalendar(year, month, day).time
                    dateButton.text = formatDate(crime.date)
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        suspectButton.setOnClickListener {
            chooseSuspect()
        }

        val resolvedActivity: ResolveInfo? =
            requireActivity().packageManager.resolveActivity(
                createPickContactIntent(),
                PackageManager.MATCH_DEFAULT_ONLY
            )

        if (resolvedActivity == null) {
            suspectButton.isEnabled = false
        }

        callButton.setOnClickListener {
            callSuspect()
        }

        reportButton.setOnClickListener {
            sendReport()
        }

        showListButton.setOnClickListener {
            showList()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_ID, crime.id.toString())
        outState.putString(KEY_TITLE, crime.title)
        outState.putLong(KEY_DATE, crime.date.time)
        outState.putBoolean(KEY_SOLVED, crime.isSolved)
        outState.putString(KEY_SUSPECT, crime.suspect)
        outState.putString(KEY_PHONE, crime.phone)
        outState.putInt(KEY_CATEGORY, crime.category)
    }

    private fun restoreCrime(state: Bundle): Crime {
        return Crime(
            id = UUID.fromString(state.getString(KEY_ID) ?: UUID.randomUUID().toString()),
            title = state.getString(KEY_TITLE) ?: "",
            date = Date(state.getLong(KEY_DATE, System.currentTimeMillis())),
            isSolved = state.getBoolean(KEY_SOLVED, false),
            suspect = state.getString(KEY_SUSPECT) ?: "",
            phone = state.getString(KEY_PHONE) ?: "",
            category = state.getInt(KEY_CATEGORY, 0)
        )
    }

    private fun createPickContactIntent(): Intent {
        return Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI)
    }

    private fun hasContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun chooseSuspect() {
        if (hasContactsPermission()) {
            pickContact.launch(createPickContactIntent())
        } else {
            contactsPermission.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    private fun setSuspect(contactUri: Uri) {
        val queryFields = arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.DISPLAY_NAME
        )

        var contactId = ""
        var name = ""

        val cursor = requireActivity().contentResolver
            .query(contactUri, queryFields, null, null, null)

        cursor?.use {
            if (it.moveToFirst()) {
                contactId = it.getString(0) ?: ""
                name = it.getString(1) ?: ""
            }
        }

        if (name.isBlank()) {
            return
        }

        val position = categorySpinner.selectedItemPosition
        if (categoryOfName(name) != position) {
            showLetterError(position)
            return
        }

        crime.suspect = name
        crime.phone = readPhoneNumber(contactId)
        crime.category = position
        updateSuspectButton()
    }

    private fun readPhoneNumber(contactId: String): String {
        if (!hasContactsPermission() || contactId.isBlank()) {
            return ""
        }

        val cursor = requireActivity().contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
            "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
            arrayOf(contactId),
            null
        )

        return cursor?.use {
            if (it.moveToFirst()) it.getString(0) ?: "" else ""
        } ?: ""
    }

    private fun callSuspect() {
        if (crime.suspect.isBlank()) {
            showMessage(R.string.msg_pick_suspect)
            return
        }

        val position = categorySpinner.selectedItemPosition
        if (categoryOfName(crime.suspect) != position) {
            showLetterError(position)
            return
        }

        if (crime.phone.isBlank()) {
            showMessage(R.string.no_phone_number)
            return
        }

        val dialIntent = Intent(
            Intent.ACTION_DIAL,
            Uri.fromParts("tel", crime.phone, null)
        )

        try {
            startActivity(dialIntent)
        } catch (e: ActivityNotFoundException) {
            showMessage(R.string.no_dialer_app)
        }
    }

    private fun sendReport() {
        val position = categorySpinner.selectedItemPosition
        if (crime.suspect.isNotBlank() && categoryOfName(crime.suspect) != position) {
            showLetterError(position)
            return
        }

        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, getCrimeReport())
            putExtra(
                Intent.EXTRA_SUBJECT,
                getString(R.string.crime_report_subject)
            )
        }.also { intent ->
            val chooserIntent =
                Intent.createChooser(intent, getString(R.string.send_report))
            startActivity(chooserIntent)
        }
    }

    private fun showList() {
        if (crime.title.isBlank() && crime.suspect.isBlank()) {
            startActivity(Intent(requireContext(), CrimeListActivity::class.java))
            return
        }

        if (crime.title.isBlank()) {
            showMessage(R.string.msg_enter_title)
            return
        }

        if (crime.suspect.isBlank()) {
            showMessage(R.string.msg_pick_suspect)
            return
        }

        val position = categorySpinner.selectedItemPosition
        if (categoryOfName(crime.suspect) != position) {
            showLetterError(position)
            return
        }

        crime.category = position
        preferences.saveCrime(crime)

        val intent = Intent(requireContext(), CrimeListActivity::class.java)
        intent.putExtra(CrimeListActivity.EXTRA_CRIME_ID, crime.id.toString())
        startActivity(intent)
    }

    private fun updateSuspectButton() {
        if (crime.suspect.isNotEmpty()) {
            suspectButton.text = crime.suspect
        } else {
            suspectButton.setText(R.string.crime_suspect_text)
        }
    }

    private fun categoryOfName(name: String): Int {
        val first = name.trim().firstOrNull()?.uppercaseChar() ?: return -1

        return when (first) {
            in 'А'..'Д', in 'A'..'E' -> 0
            in 'Е'..'П', 'Ё', in 'F'..'P' -> 1
            in 'Р'..'Я', in 'Q'..'Z' -> 2
            else -> -1
        }
    }

    private fun showLetterError(position: Int) {
        val categories = resources.getStringArray(R.array.crime_categories)
        val ranges = resources.getStringArray(R.array.crime_category_ranges)

        val text = getString(
            R.string.msg_letter_mismatch,
            categories.getOrElse(position) { "" },
            ranges.getOrElse(position) { "" }
        )

        Toast.makeText(requireContext(), text, Toast.LENGTH_LONG).show()
    }

    private fun showMessage(@StringRes messageId: Int) {
        Toast.makeText(requireContext(), messageId, Toast.LENGTH_SHORT).show()
    }

    private fun formatDate(date: Date): String {
        return DateFormat.format(DATE_FORMAT, date).toString()
    }

    private fun getCrimeReport(): String {
        val solvedString = if (crime.isSolved) {
            getString(R.string.crime_report_solved)
        } else {
            getString(R.string.crime_report_unsolved)
        }

        val suspect = if (crime.suspect.isBlank()) {
            getString(R.string.crime_report_no_suspect)
        } else {
            getString(R.string.crime_report_suspect, crime.suspect)
        }

        val categories = resources.getStringArray(R.array.crime_categories)
        val category = categories.getOrElse(crime.category) { "" }

        return getString(
            R.string.crime_report,
            crime.title,
            formatDate(crime.date),
            solvedString,
            suspect,
            category
        )
    }
}