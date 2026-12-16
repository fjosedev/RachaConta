package dev.fernandojose.rachaconta

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import dev.fernandojose.rachaconta.data.PersonDatabase
import dev.fernandojose.rachaconta.ui.main.MainMenuScreen
import dev.fernandojose.rachaconta.ui.people.PeopleScreen
import dev.fernandojose.rachaconta.ui.theme.RachaContaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val database = remember { PersonDatabase.getInstance(applicationContext) }
            var showPeople by rememberSaveable { mutableStateOf(false) }
            RachaContaTheme {
                if (showPeople) {
                    PeopleScreen(database = database, onBack = { showPeople = false })
                } else {
                    MainMenuScreen(onRegisterPeople = { showPeople = true })
                }
            }
        }
    }
}
