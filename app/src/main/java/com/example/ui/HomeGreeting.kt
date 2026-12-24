package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Calendar

fun getTimeBasedGreeting(hour: Int): String {
    return when (hour) {
        in 5..11 -> "Good Morning"
        in 12..16 -> "Good Afternoon"
        in 17..20 -> "Good Evening"
        else -> "Good Night"
    }
}

fun getCurrentGreeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return getTimeBasedGreeting(hour)
}

@Composable
fun rememberCurrentGreeting(): String {
    var greeting by remember {
        mutableStateOf(getCurrentGreeting())
    }

    LaunchedEffect(Unit) {
        while (isActive) {
            delay(60_000L)
            greeting = getCurrentGreeting()
        }
    }

    return greeting
}
