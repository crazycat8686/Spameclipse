package com.example.spameclipse

data class SMSItem(
    val address: String,
    val body: String,
    var isSelected: Boolean = false,
    var analysisLabel: String = "",
    var analysisScore: Int = 0
)
