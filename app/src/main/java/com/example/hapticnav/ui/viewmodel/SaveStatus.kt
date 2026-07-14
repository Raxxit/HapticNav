package com.example.hapticnav.ui.viewmodel

sealed class SaveStatus {
    object Idle : SaveStatus()
    object Averaging : SaveStatus()
    object Saved : SaveStatus()
    data class Error(val message: String) : SaveStatus()
}
