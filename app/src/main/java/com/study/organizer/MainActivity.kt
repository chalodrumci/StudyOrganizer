package com.study.organizer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.study.organizer.ui.screens.MainScreen
import com.study.organizer.ui.theme.StudyOrganizerTheme
import com.study.organizer.viewmodel.StudyViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StudyOrganizerTheme {
                val vm: StudyViewModel = viewModel()
                MainScreen(vm = vm)
            }
        }
    }
}
