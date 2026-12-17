package dev.fernandojose.rachaconta

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dev.fernandojose.rachaconta.data.PersonDatabase
import dev.fernandojose.rachaconta.ui.expenses.ExpensesScreen
import dev.fernandojose.rachaconta.ui.main.MainMenuScreen
import dev.fernandojose.rachaconta.ui.people.PeopleScreen
import dev.fernandojose.rachaconta.ui.split.SplitScreen
import dev.fernandojose.rachaconta.ui.theme.RachaContaTheme

private enum class Screen {
    MENU,
    PEOPLE,
    EXPENSES,
    SPLIT,
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val database = remember { PersonDatabase.getInstance(applicationContext) }
            RachaContaApp(database)
        }
    }
}

@Composable
internal fun RachaContaApp(database: PersonDatabase) {
    var screen by rememberSaveable { mutableStateOf(Screen.MENU) }
    var expensesReturnScreen by rememberSaveable { mutableStateOf(Screen.MENU) }
    RachaContaTheme {
        when (screen) {
            Screen.MENU ->
                MainMenuScreen(
                    database = database,
                    onRegisterPeople = { screen = Screen.PEOPLE },
                    onAddExpense = {
                        expensesReturnScreen = Screen.MENU
                        screen = Screen.EXPENSES
                    },
                    onSplit = { screen = Screen.SPLIT },
                )
            Screen.PEOPLE -> PeopleScreen(database = database, onBack = { screen = Screen.MENU })
            Screen.EXPENSES ->
                ExpensesScreen(
                    database = database,
                    onBack = { screen = expensesReturnScreen },
                    backLabelRes =
                        if (expensesReturnScreen == Screen.SPLIT) R.string.expenses_back_to_split
                        else R.string.people_back,
                )
            Screen.SPLIT ->
                SplitScreen(
                    database = database,
                    onBack = { screen = Screen.MENU },
                    onAddExpense = {
                        expensesReturnScreen = Screen.SPLIT
                        screen = Screen.EXPENSES
                    },
                )
        }
    }
}
