package dev.fernandojose.rachaconta.ui.people

import android.content.Context
import android.view.View
import android.widget.EditText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.action.ViewActions.typeText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom
import androidx.test.espresso.matcher.ViewMatchers.withHint
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.fernandojose.rachaconta.R
import dev.fernandojose.rachaconta.data.PersonDatabase
import dev.fernandojose.rachaconta.ui.theme.RachaContaTheme
import java.util.UUID
import org.hamcrest.Matcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PeopleScreenTest {
    @get:Rule val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var databaseName: String
    private lateinit var database: PersonDatabase

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        databaseName = "people-ui-test-${UUID.randomUUID()}.db"
        database = PersonDatabase(context, databaseName)
        database.registerPerson("Maria da Silva")
        database.writableDatabase.delete("pessoaParaRatear", null, null)
        composeRule.setContent { RachaContaTheme { PeopleScreen(database, onBack = {}) } }
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(databaseName)
    }

    @Test
    fun newPersonIsRegisteredAndVisible() {
        onView(withHint(R.string.people_name_hint))
            .perform(typeText("Pedro Lima"), closeSoftKeyboard())
        composeRule.onNodeWithText(context.getString(R.string.people_register)).performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            database.listParticipants() == listOf("Pedro Lima")
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Pedro Lima").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Pedro Lima").assertIsDisplayed()
        assertEquals(listOf("Pedro Lima"), database.searchPeople("ped"))
    }

    @Test
    fun longNameIsRejectedWithoutReplacingExistingText() {
        val valid = "A".repeat(100)
        onView(withHint(R.string.people_name_hint)).perform(replaceText(valid), closeSoftKeyboard())
        onView(withHint(R.string.people_name_hint)).check(matches(withText(valid)))
        onView(withHint(R.string.people_name_hint))
            .perform(
                object : ViewAction {
                    override fun getConstraints(): Matcher<View> =
                        isAssignableFrom(EditText::class.java)

                    override fun getDescription(): String = "Substituir seleção como em uma colagem"

                    override fun perform(uiController: UiController, view: View) {
                        val field = view as EditText
                        field.text.replace(0, field.length(), valid + "A")
                    }
                }
            )
        onView(withHint(R.string.people_name_hint)).check(matches(withText(valid)))
        composeRule
            .onNodeWithText(context.getString(R.string.people_name_too_long, 100))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.people_register)).performClick()
        composeRule.waitUntil(10_000) { database.listParticipants() == listOf(valid) }
    }

    @Test
    fun existingLongNameRemainsAvailableAndCanBeEdited() {
        val legacyName = "L".repeat(101)
        database.writableDatabase.execSQL(
            "INSERT INTO todasAsPessoas (nome, nome_normalizado) VALUES (?, ?)",
            arrayOf(legacyName, legacyName.lowercase()),
        )
        onView(withHint(R.string.people_name_hint)).perform(typeText("LLL"), closeSoftKeyboard())
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText(legacyName).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(legacyName).performScrollTo().performClick()
        onView(withHint(R.string.people_name_hint)).check(matches(withText(legacyName)))
        composeRule
            .onNodeWithText(context.getString(R.string.people_register))
            .performScrollTo()
            .performClick()
        composeRule
            .onNodeWithText(context.getString(R.string.people_name_too_long, 100))
            .performScrollTo()
            .assertIsDisplayed()
        onView(withHint(R.string.people_name_hint))
            .perform(replaceText("L".repeat(100)), closeSoftKeyboard())
        composeRule
            .onNodeWithText(context.getString(R.string.people_register))
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(10_000) { database.listParticipants() == listOf("L".repeat(100)) }
        assertEquals(listOf("L".repeat(100), legacyName), database.searchPeople("lll"))
    }

    @Test
    fun suggestionsFollowTheLatestTextAndDisappearWhenThereAreNoMatches() {
        database.registerPerson("Mariana Costa")
        database.writableDatabase.delete("pessoaParaRatear", null, null)
        onView(withHint(R.string.people_name_hint)).perform(typeText("Mar"), closeSoftKeyboard())
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Maria da Silva").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("Mariana Costa").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Maria da Silva").assertIsDisplayed()
        composeRule.onNodeWithText("Mariana Costa").assertIsDisplayed()

        onView(withHint(R.string.people_name_hint))
            .perform(replaceText("Marian"), closeSoftKeyboard())
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Maria da Silva").fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithText("Mariana Costa").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Maria da Silva").assertDoesNotExist()
        onView(withHint(R.string.people_name_hint)).perform(replaceText("zzz"), closeSoftKeyboard())
        composeRule.waitUntil(10_000) {
            composeRule
                .onAllNodesWithText(context.getString(R.string.people_suggestions_heading))
                .fetchSemanticsNodes()
                .isEmpty()
        }
        composeRule.onNodeWithText("Mariana Costa").assertDoesNotExist()
    }

    @Test
    fun searchFailureIsReported() {
        composeRule.waitUntil(10_000) {
            composeRule
                .onAllNodesWithText(context.getString(R.string.people_empty))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        database.writableDatabase.execSQL("DROP TABLE todasAsPessoas")
        onView(withHint(R.string.people_name_hint)).perform(typeText("Mar"), closeSoftKeyboard())
        composeRule.waitUntil(10_000) {
            composeRule
                .onAllNodesWithText(context.getString(R.string.people_search_error))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule
            .onNodeWithText(context.getString(R.string.people_search_error))
            .assertIsDisplayed()
    }

    @Test
    fun userCanSelectSuggestionAndRegisterWithoutDuplicates() {
        composeRule.onNodeWithText(context.getString(R.string.people_register)).performClick()
        composeRule
            .onNodeWithText(context.getString(R.string.people_name_required))
            .assertIsDisplayed()

        onView(withHint(R.string.people_name_hint)).perform(typeText("Mar"), closeSoftKeyboard())
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Maria da Silva").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule
            .onNodeWithText(context.getString(R.string.people_suggestions_heading))
            .assertIsDisplayed()
        composeRule.onNodeWithText("Maria da Silva").performScrollTo().performClick()
        onView(withHint(R.string.people_name_hint)).check(matches(withText("Maria da Silva")))
        composeRule
            .onNodeWithText(context.getString(R.string.people_suggestions_heading))
            .assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.people_register)).performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            database.listParticipants() == listOf("Maria da Silva")
        }
        composeRule.onNodeWithText("Maria da Silva").assertIsDisplayed()

        onView(withHint(R.string.people_name_hint))
            .perform(replaceText(" maria DA SILVA "), closeSoftKeyboard())
        composeRule.onNodeWithText(context.getString(R.string.people_register)).performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule
                .onAllNodesWithText(context.getString(R.string.people_duplicate))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithText(context.getString(R.string.people_duplicate)).assertIsDisplayed()
        assertEquals(listOf("Maria da Silva"), database.listParticipants())
    }
}
