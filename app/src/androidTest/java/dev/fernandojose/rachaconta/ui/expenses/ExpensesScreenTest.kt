package dev.fernandojose.rachaconta.ui.expenses

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.fernandojose.rachaconta.R
import dev.fernandojose.rachaconta.data.PersonDatabase
import dev.fernandojose.rachaconta.ui.theme.RachaContaTheme
import java.util.UUID
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExpensesScreenTest {
    @get:Rule val composeRule = createComposeRule()
    private lateinit var context: Context
    private lateinit var databaseName: String
    private lateinit var database: PersonDatabase

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        databaseName = "expenses-ui-${UUID.randomUUID()}.db"
        database = PersonDatabase(context, databaseName)
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(databaseName)
    }

    @Test
    fun sharedExpenseCanBeAddedWithoutParticipants() {
        composeRule.setContent { RachaContaTheme { ExpensesScreen(database, onBack = {}) } }
        composeRule.waitUntil(10_000) {
            composeRule
                .onAllNodesWithText(context.getString(R.string.expenses_no_people))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule
            .onNodeWithText(context.getString(R.string.expenses_add))
            .performScrollTo()
            .performClick()
        composeRule
            .onNodeWithText(context.getString(R.string.expenses_description_required))
            .assertIsDisplayed()
        composeRule
            .onNodeWithText(context.getString(R.string.expenses_description))
            .performTextInput("Jantar")
        composeRule
            .onNodeWithText(context.getString(R.string.expenses_amount))
            .performTextInput("45,50")
        composeRule.onNodeWithText(context.getString(R.string.expenses_shared)).performClick()
        composeRule
            .onNodeWithText(context.getString(R.string.expenses_add))
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(10_000) { database.listExpenses().size == 1 }
        val expense = database.listExpenses().single()
        assertEquals("Jantar", expense.description)
        assertEquals(4550L, expense.amountCents)
        assertNull(expense.participantId)
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Jantar").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Jantar").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun invalidAmountsAreRejectedAndCorrectedValueCanBeSaved() {
        composeRule.setContent { RachaContaTheme { ExpensesScreen(database, onBack = {}) } }
        composeRule.waitUntil(10_000) {
            composeRule
                .onAllNodesWithText(context.getString(R.string.expenses_no_people))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule
            .onNodeWithText(context.getString(R.string.expenses_description))
            .performTextInput("Jantar")
        composeRule.onNodeWithText(context.getString(R.string.expenses_shared)).performClick()
        for (invalid in listOf("0", "1,234", "92233720368547758,08")) {
            composeRule
                .onNodeWithText(context.getString(R.string.expenses_amount))
                .performTextReplacement(invalid)
            composeRule
                .onNodeWithText(context.getString(R.string.expenses_add))
                .performScrollTo()
                .performClick()
            composeRule
                .onNodeWithText(context.getString(R.string.expenses_invalid_amount))
                .assertIsDisplayed()
            assertTrue(database.listExpenses().isEmpty())
        }
        composeRule
            .onNodeWithText(context.getString(R.string.expenses_amount))
            .performTextReplacement("0,01")
        composeRule
            .onNodeWithText(context.getString(R.string.expenses_add))
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(10_000) { database.listExpenses().size == 1 }
        assertEquals(1L, database.listExpenses().single().amountCents)
    }

    @Test
    fun invalidEditsAreBlockedWithFeedback() {
        composeRule.setContent { RachaContaTheme { ExpensesScreen(database, onBack = {}) } }
        val description =
            composeRule.onNodeWithText(context.getString(R.string.expenses_description))
        val amount = composeRule.onNodeWithText(context.getString(R.string.expenses_amount))
        description.performTextReplacement("a".repeat(100))
        description.performTextReplacement("a".repeat(101))
        description.assertTextContains("a".repeat(100))
        composeRule
            .onNodeWithText(
                context.getString(R.string.expenses_description_too_long, 100),
                useUnmergedTree = true,
            )
            .performScrollTo()
            .assertIsDisplayed()
        amount.performTextReplacement("10,00")
        for (invalid in listOf("10,000", "abc", "92233720368547758,08")) {
            amount.performTextReplacement(invalid)
            amount.assertTextContains("10,00")
            composeRule
                .onNodeWithText(
                    context.getString(R.string.expenses_amount_input_error),
                    useUnmergedTree = true,
                )
                .performScrollTo()
                .assertIsDisplayed()
        }
        amount.performTextReplacement("10,01")
        amount.assertTextContains("10,01")
    }

    @Test
    fun failedSaveShowsErrorAndCanBeRetried() {
        database.writableDatabase.execSQL(
            """CREATE TRIGGER reject_expense BEFORE INSERT ON despesas
               BEGIN SELECT RAISE(ABORT, 'rejected'); END"""
        )
        composeRule.setContent { RachaContaTheme { ExpensesScreen(database, onBack = {}) } }
        composeRule.waitUntil(10_000) {
            composeRule
                .onAllNodesWithText(context.getString(R.string.expenses_no_people))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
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
        composeRule.waitUntil(10_000) {
            composeRule
                .onAllNodesWithText(context.getString(R.string.expenses_save_error))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule
            .onNodeWithText(context.getString(R.string.expenses_save_error))
            .assertIsDisplayed()
        assertTrue(database.listExpenses().isEmpty())
        database.writableDatabase.execSQL("DROP TRIGGER reject_expense")
        composeRule
            .onNodeWithText(context.getString(R.string.expenses_add))
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(10_000) { database.listExpenses().size == 1 }
        assertEquals(1000L, database.listExpenses().single().amountCents)
    }

    @Test
    fun individualExpenseRequiresAndStoresSelectedParticipant() {
        database.registerPerson("Ana")
        composeRule.setContent { RachaContaTheme { ExpensesScreen(database, onBack = {}) } }
        composeRule.waitUntil(10_000) {
            composeRule
                .onAllNodesWithText(context.getString(R.string.expenses_empty))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule
            .onNodeWithText(context.getString(R.string.expenses_description))
            .performTextInput("Bebida")
        composeRule
            .onNodeWithText(context.getString(R.string.expenses_amount))
            .performTextInput("10")
        composeRule
            .onNodeWithText(context.getString(R.string.expenses_add))
            .performScrollTo()
            .performClick()
        composeRule
            .onNodeWithText(context.getString(R.string.expenses_person_required))
            .assertIsDisplayed()
        composeRule
            .onNodeWithText(context.getString(R.string.expenses_select_person))
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText("Ana").performClick()
        composeRule
            .onNodeWithText(context.getString(R.string.expenses_add))
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(10_000) { database.listExpenses().size == 1 }
        val expense = database.listExpenses().single()
        assertEquals("Ana", expense.participantName)
        assertEquals(1000L, expense.amountCents)
    }
}
