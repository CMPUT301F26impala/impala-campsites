package com.impala.campala

import android.app.Application
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * A class that handles the Firestore setup
 */
// i got ai to make this cuz setting up this db thing was hell
// (Github Copilot, "Setup the firebase cli to launch when a debug build is made", 2026-10-22)
// pretty bad name, but it looks like some kind of base layer
// for the app so maybe that works
class CampalaApplication : Application() {
    // THIS IS WHAT WE USE TO CONTROL IF WE WANT THE EMULATORS OR NOT
    // It's set to false so that when we do builds for the demo, they use real firebase
    // If you are testing things, set it to true, but flip it back to false before you merge into main
    private val useEmulators = false

    // Tests ALWAYS need the emulators
    private val isTest: Boolean = try {
        Class.forName("androidx.test.platform.app.InstrumentationRegistry")
        true
    } catch (e: ClassNotFoundException) {
        false
    }

    override fun onCreate() {
        super.onCreate()

        if (if (isTest) true else useEmulators) {
            FirebaseFirestore.getInstance().useEmulator("127.0.0.1", 8080)
            FirebaseAuth.getInstance().useEmulator("127.0.0.1",9099)
        }
    }
}