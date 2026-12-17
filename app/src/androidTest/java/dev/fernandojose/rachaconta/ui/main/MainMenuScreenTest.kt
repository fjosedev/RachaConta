package dev.fernandojose.rachaconta.ui.main

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.typeText
import androidx.test.espresso.matcher.ViewMatchers.withHint
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.fernandojose.rachaconta.R
import dev.fernandojose.rachaconta.RachaContaApp
import dev.fernandojose.rachaconta.data.PersonDatabase
import dev.fernandojose.rachaconta.data.formatAmountInReais
import java.util.UUID
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainMenuScreenTest {
    @get:Rule val composeRule = createComposeRule()
    private lateinit var context: Context
    private lateinit var databaseName: String
    private lateinit var database: PersonDatabase

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        databaseName = "main-menu-ui-${UUID.randomUUID()}.db"
        database = PersonDatabase(context, databaseName)
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(databaseName)
    }

    @Test
    fun emptyDatabaseShowsZeroValues() {
        composeRule.setContent { RachaContaApp(database) }
        composeRule.waitUntil(10_000) {
            composeRule
                .onAllNodesWithText(formatAmountInReais(0))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithText(formatAmountInReais(0)).assertIsDisplayed()
        composeRule
            .onNodeWithText(
                context.resources.getQuantityString(R.plurals.main_menu_people_count, 0, 0)
            )
            .assertIsDisplayed()
        composeRule
            .onNodeWithText(
                context.resources.getQuantityString(R.plurals.main_menu_expenses_count, 0, 0)
            )
            .assertIsDisplayed()
    }

    @Test
    fun sharedExpenseIsIncludedEvenWithoutParticipants() {
        database.addExpense("Jantar", 100, null)
        composeRule.setContent { RachaContaApp(database) }
        composeRule.waitUntil(10_000) {
            composeRule
                .onAllNodesWithText(formatAmountInReais(100))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule
            .onNodeWithText(
                context.resources.getQuantityString(R.plurals.main_menu_people_count, 0, 0)
            )
            .assertIsDisplayed()
        composeRule
            .onNodeWithText(
                context.resources.getQuantityString(R.plurals.main_menu_expenses_count, 1, 1)
            )
            .assertIsDisplayed()
    }

    @Test
    fun summaryUpdatesAfterExpensesAndPeopleAreAdded() {
        database.registerPerson("Maria")
        database.writableDatabase.delete("pessoaParaRatear", null, null)
        database.registerPerson("Ana")
        val ana = database.listParticipantDetails().single()
        database.addExpense("Jantar", 1000, null)
        database.addExpense("Bebida", 250, ana.id)
        composeRule.setContent { RachaContaApp(database) }
        composeRule.waitUntil(10_000) {
            composeRule
                .onAllNodesWithText(formatAmountInReais(1250))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule
            .onNodeWithText(
                context.resources.getQuantityString(R.plurals.main_menu_people_count, 1, 1)
            )
            .assertIsDisplayed()
        composeRule
            .onNodeWithText(
                context.resources.getQuantityString(R.plurals.main_menu_expenses_count, 2, 2)
            )
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.main_menu_expenses)).performClick()
        composeRule
            .onNodeWithText(context.getString(R.string.expenses_description))
            .performTextInput("Café")
        composeRule
            .onNodeWithText(context.getString(R.string.expenses_amount))
            .performTextInput("2,50")
        composeRule
            .onNode(hasText(context.getString(R.string.expenses_shared)) and hasClickAction())
            .performClick()
        composeRule
            .onNodeWithText(context.getString(R.string.expenses_add))
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(10_000) { database.listExpenses().size == 3 }
        composeRule
            .onNodeWithContentDescription(context.getString(R.string.people_back))
            .performClick()
        composeRule.waitUntil(10_000) {
            composeRule
                .onAllNodesWithText(formatAmountInReais(1500))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule
            .onNodeWithText(
                context.resources.getQuantityString(R.plurals.main_menu_expenses_count, 3, 3)
            )
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.main_menu_people)).performClick()
        onView(withHint(R.string.people_name_hint)).perform(typeText("Bruno"), closeSoftKeyboard())
        composeRule.onNodeWithText(context.getString(R.string.people_register)).performClick()
        composeRule.waitUntil(10_000) { database.listParticipants().size == 2 }
        composeRule
            .onNodeWithContentDescription(context.getString(R.string.people_back))
            .performClick()
        composeRule.waitUntil(10_000) {
            composeRule
                .onAllNodesWithText(
                    context.resources.getQuantityString(R.plurals.main_menu_people_count, 2, 2)
                )
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithText(formatAmountInReais(1500)).assertIsDisplayed()
    }

    @Test
    fun databaseErrorIsVisibleAndRetryReloadsTheSummary() {
        database.writableDatabase.execSQL("DROP TABLE despesas")
        composeRule.setContent { RachaContaApp(database) }
        composeRule.waitUntil(10_000) {
            composeRule
                .onAllNodesWithText(context.getString(R.string.main_menu_summary_error))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule
            .onNodeWithText(context.getString(R.string.main_menu_summary_error))
            .assertIsDisplayed()
        composeRule.onNodeWithText(formatAmountInReais(0)).assertDoesNotExist()
        database.writableDatabase.execSQL(
            """CREATE TABLE despesas (
                id INTEGER PRIMARY KEY,
                descricao TEXT NOT NULL CHECK(length(trim(descricao)) > 0),
                valor_centavos INTEGER NOT NULL CHECK(valor_centavos > 0),
                pessoa_id INTEGER REFERENCES pessoaParaRatear(pessoa_id)
            )"""
        )
        composeRule.onNodeWithText(context.getString(R.string.people_retry)).performClick()
        composeRule.waitUntil(10_000) {
            composeRule
                .onAllNodesWithText(formatAmountInReais(0))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule
            .onNodeWithText(context.getString(R.string.main_menu_summary_error))
            .assertDoesNotExist()
    }

    @Test
    fun overflowingSumShowsErrorInsteadOfIncorrectTotal() {
        database.addExpense("Grande", Long.MAX_VALUE, null)
        database.addExpense("Outro", 1, null)
        composeRule.setContent { RachaContaApp(database) }
        composeRule.waitUntil(10_000) {
            composeRule
                .onAllNodesWithText(context.getString(R.string.main_menu_summary_overflow))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule
            .onNodeWithText(context.getString(R.string.main_menu_summary_overflow))
            .assertIsDisplayed()
        composeRule.onNodeWithText(formatAmountInReais(0)).assertDoesNotExist()
    }
}
