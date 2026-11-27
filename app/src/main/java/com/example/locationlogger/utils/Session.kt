package com.example.locationlogger.utils

import android.content.Context
import android.content.SharedPreferences
import kotlin.collections.orEmpty
import kotlin.collections.sorted

object Session {
    private const val FILE = "session"
    private const val KEY_ACTIVE = "active_email"
    private const val KEY_ACCOUNTS = "known_accounts"
    private const val KEY_SELECTED_ENTRY = "selected_entry_id"

    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    }

    val activeEmail: String?
        get() = prefs.getString(KEY_ACTIVE, null)

    val knownEmails: List<String>
        get() = prefs.getStringSet(KEY_ACCOUNTS, emptySet()).orEmpty().sorted()

    var selectedEntryId: String?
        get() = prefs.getString(KEY_SELECTED_ENTRY, null)
        set(value) = prefs.edit().putString(KEY_SELECTED_ENTRY, value).apply()

    fun signIn(email: String) {
        val accounts = knownEmails.toMutableSet().apply { add(email) }
        prefs.edit().putStringSet(KEY_ACCOUNTS, accounts).putString(KEY_ACTIVE, email).apply()
    }

    fun switchTo(email: String) {
        if (email in knownEmails) prefs.edit().putString(KEY_ACTIVE, email).apply()
    }

    fun signOut(email: String): String? {
        val remaining = knownEmails.filterNot { it == email }
        val newActive = if (activeEmail == email) remaining.firstOrNull() else activeEmail
        prefs.edit()
            .putStringSet(KEY_ACCOUNTS, remaining.toSet())
            .putString(KEY_ACTIVE, newActive)
            .apply()
        return newActive
    }
}