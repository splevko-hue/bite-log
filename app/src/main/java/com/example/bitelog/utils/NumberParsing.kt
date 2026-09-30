package com.example.bitelog.utils

// Accepts both "12.5" and "12,5" — decimal keyboards and String.format use the device locale.
fun String.toDecimalOrNull(): Double? = trim().replace(',', '.').toDoubleOrNull()
