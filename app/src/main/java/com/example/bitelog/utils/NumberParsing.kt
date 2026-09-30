package com.example.bitelog.utils

// Accepts both "12.5" and "12,5" — decimal keyboards and String.format use the device locale.
fun String.toDecimalOrNull(): Double? = trim().replace(',', '.').toDoubleOrNull()

// "12" instead of "12.0" when pre-filling input fields.
fun Double.toInputText(): String = if (this % 1.0 == 0.0) "%.0f".format(this) else toString()
