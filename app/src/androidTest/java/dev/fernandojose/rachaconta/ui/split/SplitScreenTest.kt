package dev.fernandojose.rachaconta.ui.split

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.fernandojose.rachaconta.R
import dev.fernandojose.rachaconta.data.PersonDatabase
import dev.fernandojose.rachaconta.data.formatAmountInReais
import dev.fernandojose.rachaconta.ui.main.MainMenuScreen
import dev.fernandojose.rachaconta.ui.theme.RachaContaTheme
import java.util.UUID
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SplitScreenTest {
    @get:Rule val composeRule = createComposeRule()
    private lateinit var context: Context
    private lateinit var databaseName: String
    private lateinit var database: PersonDatabase

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        databaseName = "split-ui-${UUID.randomUUID()}.db"
        database = PersonDatabase(context, databaseName)
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(databaseName)
    }

    @Test
    fun menuOpensSplitAndShowsAmountsFromDatabase() {
        database.registerPerson("Bruno")
        database.registerPerson("Ana")
        val ana = database.listParticipantDetails().first { it.name == "Ana" }
        database.addExpense("Compartilhada", 1001, null)
        database.addExpense("Individual", 200, ana.id)
        composeRule.setContent {
            var showSplit by remember { mutableStateOf(false) }
            RachaContaTheme {
                if (showSplit) SplitScreen(database, onBack = { showSplit = false })
                else
                    MainMenuScreen(
                        onRegisterPeople = {},
                        onAddExpense = {},
                        onSplit = { showSplit = true },
                    )
            }
        }
        composeRule.onNodeWithText(context.getString(R.string.main_menu_split)).performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Ana").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(formatAmountInReais(1201)).assertIsDisplayed()
        composeRule.onNodeWithText("Ana").assertIsDisplayed()
        composeRule.onNodeWithText(formatAmountInReais(701)).assertIsDisplayed()
        composeRule.onNodeWithText("Bruno").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(formatAmountInReais(500)).performScrollTo().assertIsDisplayed()
        composeRule
            .onNodeWithContentDescription(context.getString(R.string.people_back))
            .performClick()
        composeRule.onNodeWithText(context.getString(R.string.main_menu_title)).assertIsDisplayed()
    }

    @Test
    fun noParticipantsShowsGuidanceEvenWhenSharedExpenseExists() {
        database.addExpense("Jantar", 100, null)
        composeRule.setContent { RachaContaTheme { SplitScreen(database, onBack = {}) } }
        composeRule.waitUntil(10_000) {
            composeRule
                .onAllNodesWithText(context.getString(R.string.split_no_people))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithText(context.getString(R.string.split_no_people)).assertIsDisplayed()
    }

    @Test
    fun noExpensesShowsGuidance() {
        database.registerPerson("Ana")
        composeRule.setContent { RachaContaTheme { SplitScreen(database, onBack = {}) } }
        composeRule.waitUntil(10_000) {
            composeRule
                .onAllNodesWithText(context.getString(R.string.split_no_expenses))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule
            .onNodeWithText(context.getString(R.string.split_no_expenses))
            .assertIsDisplayed()
    }

    @Test
    fun overflowingTotalShowsErrorInsteadOfIncorrectValues() {
        database.registerPerson("Ana")
        database.addExpense("Grande", Long.MAX_VALUE, null)
        database.addExpense("Outro", 1, null)
        composeRule.setContent { RachaContaTheme { SplitScreen(database, onBack = {}) } }
        composeRule.waitUntil(10_000) {
            composeRule
                .onAllNodesWithText(context.getString(R.string.split_overflow_error))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule
            .onNodeWithText(context.getString(R.string.split_overflow_error))
            .assertIsDisplayed()
    }
}
