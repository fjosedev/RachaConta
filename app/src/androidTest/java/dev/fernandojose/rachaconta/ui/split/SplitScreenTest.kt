package dev.fernandojose.rachaconta.ui.split

import android.content.Context
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onParent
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
import dev.fernandojose.rachaconta.ui.theme.RachaContaTheme
import java.util.UUID
import org.junit.After
import org.junit.Assert.assertEquals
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
        composeRule.setContent { RachaContaApp(database) }
        composeRule.onNodeWithText(context.getString(R.string.main_menu_split)).performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Ana").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(formatAmountInReais(1201)).assertIsDisplayed()
        composeRule
            .onNodeWithText(context.getString(R.string.split_shared_total, 2))
            .assertIsDisplayed()
        composeRule.onNodeWithText(formatAmountInReais(1001)).assertIsDisplayed()
        composeRule.onNodeWithText(formatAmountInReais(200)).assertIsDisplayed()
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
    fun exampleFromAssignmentShowsEachPersonsCorrectAmount() {
        database.registerPerson("Maria da Silva")
        database.registerPerson("José Pereira")
        database.registerPerson("Pedro Lima")
        val jose = database.listParticipantDetails().first { it.name == "José Pereira" }
        database.addExpense("Jantar", 4500, null)
        database.addExpense("Bebida compartilhada", 1500, null)
        database.addExpense("Bebida individual", 1000, jose.id)

        composeRule.setContent { RachaContaApp(database) }
        composeRule.onNodeWithText(context.getString(R.string.main_menu_split)).performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("José Pereira").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(formatAmountInReais(7000)).assertIsDisplayed()
        composeRule.onNodeWithText(formatAmountInReais(6000)).assertIsDisplayed()
        composeRule.onNodeWithText(formatAmountInReais(1000)).assertIsDisplayed()
        for ((name, amount) in
            listOf("Maria da Silva" to 2000L, "José Pereira" to 3000L, "Pedro Lima" to 2000L)) {
            composeRule
                .onNodeWithText(name)
                .performScrollTo()
                .onParent()
                .assert(hasAnyDescendant(hasText(formatAmountInReais(amount))))
        }
    }

    @Test
    fun addExpenseFromSplitReturnsToUpdatedSplit() {
        database.registerPerson("Ana")
        database.registerPerson("Bruno")
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { RachaContaApp(database) }
        composeRule.onNodeWithText(context.getString(R.string.main_menu_split)).performClick()
        composeRule.waitUntil(10_000) {
            composeRule
                .onAllNodesWithText(context.getString(R.string.split_no_expenses))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithText(context.getString(R.string.split_add_expense)).performClick()
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule
            .onNodeWithText(context.getString(R.string.expenses_description))
            .performTextInput("Jantar")
        composeRule
            .onNodeWithText(context.getString(R.string.expenses_amount))
            .performTextInput("10,00")
        composeRule.onNodeWithText(context.getString(R.string.expenses_shared)).performClick()
        composeRule
            .onNodeWithText(context.getString(R.string.expenses_add))
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(10_000) { database.listExpenses().size == 1 }
        composeRule
            .onNodeWithContentDescription(context.getString(R.string.expenses_back_to_split))
            .performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Ana").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(context.getString(R.string.split_per_person)).assertIsDisplayed()
        composeRule
            .onNodeWithText(context.getString(R.string.split_shared_total, 2))
            .assertIsDisplayed()
        assertEquals(
            2,
            composeRule.onAllNodesWithText(formatAmountInReais(1000)).fetchSemanticsNodes().size,
        )
        composeRule
            .onNodeWithContentDescription(context.getString(R.string.people_back))
            .performClick()
        composeRule.onNodeWithText(context.getString(R.string.main_menu_expenses)).performClick()
        composeRule
            .onNodeWithContentDescription(context.getString(R.string.people_back))
            .performClick()
        composeRule.onNodeWithText(context.getString(R.string.main_menu_title)).assertIsDisplayed()
    }

    @Test
    fun sharedExpenseIsRecalculatedAfterRegisteringAnotherPerson() {
        database.registerPerson("Ana")
        database.registerPerson("Bruno")
        database.addExpense("Jantar", 1000, null)
        composeRule.setContent { RachaContaApp(database) }
        composeRule.onNodeWithText(context.getString(R.string.main_menu_split)).performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Ana").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule
            .onNodeWithText("Ana")
            .onParent()
            .assert(hasAnyDescendant(hasText(formatAmountInReais(500))))
        composeRule
            .onNodeWithContentDescription(context.getString(R.string.people_back))
            .performClick()
        composeRule.onNodeWithText(context.getString(R.string.main_menu_people)).performClick()
        onView(withHint(R.string.people_name_hint)).perform(typeText("Carla"), closeSoftKeyboard())
        composeRule.onNodeWithText(context.getString(R.string.people_register)).performClick()
        composeRule.waitUntil(10_000) { database.listParticipants().size == 3 }
        composeRule
            .onNodeWithContentDescription(context.getString(R.string.people_back))
            .performClick()
        composeRule.onNodeWithText(context.getString(R.string.main_menu_split)).performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Carla").fetchSemanticsNodes().isNotEmpty()
        }
        for ((name, cents) in listOf("Ana" to 334L, "Bruno" to 333L, "Carla" to 333L)) {
            composeRule
                .onNodeWithText(name)
                .performScrollTo()
                .onParent()
                .assert(hasAnyDescendant(hasText(formatAmountInReais(cents))))
        }
        composeRule
            .onNodeWithText(context.getString(R.string.split_shared_total, 3))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun noParticipantsShowsGuidanceEvenWhenSharedExpenseExists() {
        database.addExpense("Jantar", 100, null)
        composeRule.setContent {
            RachaContaTheme { SplitScreen(database, onBack = {}, onAddExpense = {}) }
        }
        composeRule.waitUntil(10_000) {
            composeRule
                .onAllNodesWithText(context.getString(R.string.split_no_people))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithText(context.getString(R.string.split_no_people)).assertIsDisplayed()
        composeRule
            .onNodeWithText(context.getString(R.string.split_add_expense))
            .assertIsDisplayed()
    }

    @Test
    fun noExpensesShowsGuidance() {
        database.registerPerson("Ana")
        composeRule.setContent {
            RachaContaTheme { SplitScreen(database, onBack = {}, onAddExpense = {}) }
        }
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
        composeRule.setContent {
            RachaContaTheme { SplitScreen(database, onBack = {}, onAddExpense = {}) }
        }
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
