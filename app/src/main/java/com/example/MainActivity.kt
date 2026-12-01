package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.repository.MiroFishRepository
import com.example.navigation.AppNavGraph
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getDatabase(applicationContext)
        val preferencesManager = PreferencesManager(applicationContext)
        val repository = MiroFishRepository(database, preferencesManager)

        setContent {
            MyApplicationTheme {
                AppNavGraph(
                    database = database,
                    preferencesManager = preferencesManager,
                    repository = repository
                )
            }
        }
    }
}
