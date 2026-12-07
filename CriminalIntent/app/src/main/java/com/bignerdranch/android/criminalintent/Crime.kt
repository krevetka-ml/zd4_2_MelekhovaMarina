package com.bignerdranch.android.criminalintent

import java.util.Date

data class Crime(
    var id: Int = 0,
    var title: String = "",
    var date: Date = Date(),
    var isSolved: Boolean = false,
    var suspect: String = "",
    var photoFileName: String? = null
)