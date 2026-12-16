package dev.fernandojose.rachaconta.data

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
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
    fun upgradeFromVersionOnePreservesPeopleAndPersistsExpenses() {
        database.close()
        context.openOrCreateDatabase(databaseName, Context.MODE_PRIVATE, null).use { legacy ->
            legacy.execSQL(
                "CREATE TABLE todasAsPessoas (id INTEGER PRIMARY KEY, nome TEXT NOT NULL, nome_normalizado TEXT NOT NULL UNIQUE)"
            )
            legacy.execSQL(
                "CREATE TABLE pessoaParaRatear (pessoa_id INTEGER PRIMARY KEY REFERENCES todasAsPessoas(id))"
            )
            legacy.execSQL(
                "INSERT INTO todasAsPessoas VALUES (1, 'Ana', 'ana'), (2, 'Bruno', 'bruno')"
            )
            legacy.execSQL("INSERT INTO pessoaParaRatear VALUES (1)")
            legacy.version = 1
        }
        database = PersonDatabase(context, databaseName)
        assertEquals(listOf("Ana"), database.listParticipants())
        assertEquals(listOf("Bruno"), database.searchPeople("br"))
        val sharedId = database.addExpense("Jantar", 4500, null)
        val individualId = database.addExpense("Bebida", 1000, 1)
        database.close()
        database = PersonDatabase(context, databaseName)
        assertEquals(
            listOf(
                Expense(individualId, "Bebida", 1000, 1, "Ana"),
                Expense(sharedId, "Jantar", 4500, null, null),
            ),
            database.listExpenses(),
        )
        assertEquals(listOf("Ana"), database.listParticipants())
    }

    @Test
    fun individualExpenseCannotReferenceSomeoneOutsideTheSplit() {
        database.registerPerson("Ana")
        val id = database.listParticipantDetails().single().id
        database.writableDatabase.delete("pessoaParaRatear", null, null)
        assertThrows(SQLiteException::class.java) { database.addExpense("Bebida", 1000, id) }
        assertEquals(emptyList<Expense>(), database.listExpenses())
        assertEquals(listOf("Ana"), database.searchPeople("an"))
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
