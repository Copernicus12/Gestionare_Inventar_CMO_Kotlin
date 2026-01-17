package com.example.proiect_cmo

import android.content.Context
import android.os.Bundle
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics

object FirebaseHelper {
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        try {
            FirebaseApp.initializeApp(context)
            initialized = true
        } catch (_: Exception) {
            initialized = false
        }
    }

    fun logEvent(context: Context, name: String) {
        if (!initialized) {
            init(context)
        }
        if (FirebaseApp.getApps(context).isNotEmpty()) {
            FirebaseAnalytics.getInstance(context).logEvent(name, Bundle())
        }
    }
}
