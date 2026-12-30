package com.eno33.foulee.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.eno33.foulee.FouleeApplication
import com.eno33.foulee.ui.theme.FouleeTheme

/** The goal screen. System back closes it and returns to the home screen. */
class GoalActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = (application as FouleeApplication).ports.goals
        setContent { FouleeTheme { GoalRoute(store, onBack = ::finish) } }
    }
}
