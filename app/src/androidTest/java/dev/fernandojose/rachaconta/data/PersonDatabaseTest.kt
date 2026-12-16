package dev.fernandojose.rachaconta.data

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PersonDatabaseTest {
    private lateinit var context: Context
    private lateinit var databaseName: String
    private lateinit var database: PersonDatabase

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        databaseName = "person-test-${UUID.randomUUID()}.db"
        database = PersonDatabase(context, databaseName)
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(databaseName)
    }

    @Test
    fun registerPersistsInBothTablesAcrossReopening() {
        assertEquals(RegistrationResult.ADDED, database.registerPerson("  Maria da Silva  "))
        database.close()
        database = PersonDatabase(context, databaseName)
        assertEquals(listOf("Maria da Silva"), database.searchPeople("mar"))
        assertEquals(listOf("Maria da Silva"), database.listParticipants())
    }

    @Test
    fun repeatedNamesAreNotAddedTwiceIgnoringCaseAndUnicodeComposition() {
        assertEquals(RegistrationResult.ADDED, database.registerPerson("José"))
        assertEquals(
            RegistrationResult.ALREADY_REGISTERED,
            database.registerPerson("  JOSE\u0301  "),
        )
        assertEquals(listOf("José"), database.listParticipants())
        assertEquals(listOf("José"), database.searchPeople("JOSÉ"))
    }

    @Test
    fun searchesEscapeSqlWildcards() {
        database.registerPerson("A_B")
        database.registerPerson("A%B")
        database.registerPerson("Axx")
        assertEquals(listOf("A_B"), database.searchPeople("A_"))
        assertEquals(listOf("A%B"), database.searchPeople("A%"))
    }

    @Test
    fun catalogPersonCanBeAddedBackToTheCurrentSplit() {
        database.registerPerson("Ana")
        database.writableDatabase.delete("pessoaParaRatear", null, null)
        assertEquals(listOf("Ana"), database.searchPeople("An"))
        assertEquals(RegistrationResult.ADDED, database.registerPerson("ANA"))
        assertEquals(listOf("Ana"), database.listParticipants())
    }
}
