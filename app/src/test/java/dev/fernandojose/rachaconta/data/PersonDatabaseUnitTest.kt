package dev.fernandojose.rachaconta.data

import android.content.Context
import android.database.sqlite.SQLiteException
import java.util.UUID
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PersonDatabaseUnitTest {
    private lateinit var context: Context
    private lateinit var databaseName: String
    private lateinit var database: PersonDatabase

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        databaseName = "person-unit-${UUID.randomUUID()}.db"
        database = PersonDatabase(context, databaseName)
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(databaseName)
    }

    @Test
    fun blankNamesAreRejectedWithoutPersistingParticipants() {
        assertThrows(IllegalArgumentException::class.java) { database.registerPerson("  \t\n") }
        assertEquals(emptyList<String>(), database.listParticipants())
        assertEquals(emptyList<String>(), database.searchPeople("  "))
    }

    @Test
    fun registrationNormalizesNamesAndPreservesOriginalSpelling() {
        assertEquals(RegistrationResult.ADDED, database.registerPerson("  José Silva  "))
        assertEquals(
            RegistrationResult.ALREADY_REGISTERED,
            database.registerPerson("JOSE\u0301 SILVA"),
        )
        assertEquals(listOf("José Silva"), database.searchPeople("  josé "))
        assertEquals(listOf("José Silva"), database.listParticipants())
    }

    @Test
    fun autocompleteUsesLiteralPrefixAndReturnsNamesInOrder() {
        database.registerPerson("Ana Maria")
        database.registerPerson("Ana Beatriz")
        database.registerPerson("Joana")
        database.registerPerson("A_B")
        database.registerPerson("A%B")
        database.registerPerson("A\\B")

        assertEquals(listOf("Ana Beatriz", "Ana Maria"), database.searchPeople("aNa"))
        assertEquals(emptyList<String>(), database.searchPeople("na"))
        assertEquals(listOf("A_B"), database.searchPeople("A_"))
        assertEquals(listOf("A%B"), database.searchPeople("A%"))
        assertEquals(listOf("A\\B"), database.searchPeople("A\\"))
    }

    @Test
    fun storedCatalogRemainsAvailableWhenPersonIsRemovedFromSplit() {
        database.registerPerson("Ana")
        database.writableDatabase.delete("pessoaParaRatear", null, null)
        assertEquals(listOf("Ana"), database.searchPeople("an"))
        assertEquals(emptyList<String>(), database.listParticipants())
        assertEquals(RegistrationResult.ADDED, database.registerPerson("ANA"))
        assertEquals(listOf("Ana"), database.listParticipants())
    }

    @Test
    fun registrationRollsBackCatalogWhenParticipantInsertionFails() {
        database.writableDatabase.execSQL(
            """CREATE TRIGGER reject_participant BEFORE INSERT ON pessoaParaRatear
               BEGIN SELECT RAISE(ABORT, 'rejected'); END"""
        )
        assertThrows(SQLiteException::class.java) { database.registerPerson("Maria") }
        assertEquals(emptyList<String>(), database.searchPeople("Maria"))
        assertEquals(emptyList<String>(), database.listParticipants())
    }

    @Test
    fun registeredDataSurvivesClosingAndReopening() {
        database.registerPerson("Pedro")
        database.close()
        database = PersonDatabase(context, databaseName)
        assertEquals(listOf("Pedro"), database.searchPeople("Pe"))
        assertEquals(listOf("Pedro"), database.listParticipants())
    }

    @Test
    fun expensesPersistWithoutSnapshottingSharedParticipants() {
        val sharedId = database.addExpense(" Jantar ", 4500, null)
        database.registerPerson("Ana")
        val ana = database.listParticipantDetails().single()
        val individualId = database.addExpense("Bebida", 1025, ana.id)
        database.registerPerson("Bruno")
        database.close()
        database = PersonDatabase(context, databaseName)

        assertEquals(
            listOf(
                Expense(individualId, "Bebida", 1025, ana.id, "Ana"),
                Expense(sharedId, "Jantar", 4500, null, null),
            ),
            database.listExpenses(),
        )
        assertEquals(listOf("Ana", "Bruno"), database.listParticipants())
    }

    @Test
    fun expensesRejectInvalidInputsAndNonparticipants() {
        assertThrows(IllegalArgumentException::class.java) {
            database.addExpense("  \t", 100, null)
        }
        assertThrows(IllegalArgumentException::class.java) {
            database.addExpense("Jantar", 0, null)
        }
        assertThrows(IllegalArgumentException::class.java) {
            database.addExpense("Jantar", -1, null)
        }
        database.registerPerson("Ana")
        val id = database.listParticipantDetails().single().id
        database.writableDatabase.delete("pessoaParaRatear", null, null)
        assertThrows(SQLiteException::class.java) { database.addExpense("Jantar", 100, id) }
        assertEquals(emptyList<Expense>(), database.listExpenses())
    }

    @Test
    fun versionOneDatabaseIsMigratedWithoutLosingPeople() {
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
        assertEquals(emptyList<Expense>(), database.listExpenses())
        database.addExpense("Café", 1250, 1)
        database.close()
        database = PersonDatabase(context, databaseName)
        assertEquals("Ana", database.listExpenses().single().participantName)
        assertEquals(listOf("Ana"), database.listParticipants())
    }

    @Test
    fun textLimitsRejectOverlongNewRecordsButPreserveExistingData() {
        val valid = "á".repeat(100)
        assertEquals(RegistrationResult.ADDED, database.registerPerson(valid))
        database.addExpense(valid, 100, null)
        assertThrows(IllegalArgumentException::class.java) { database.registerPerson(valid + "a") }
        assertThrows(IllegalArgumentException::class.java) {
            database.addExpense(valid + "a", 100, null)
        }
        assertEquals(listOf(valid), database.listParticipants())
        assertEquals(valid, database.listExpenses().single().description)
        assertEquals(100, "😀".repeat(100).characterCount())
        assertEquals(true, isTextEditAllowed("a".repeat(101), "a".repeat(100), 100))
        assertEquals(false, isTextEditAllowed(valid, valid + "a", 100))
    }

    @Test
    fun amountInputAllowsIntermediateValuesButRejectsInvalidOrOverflowingText() {
        listOf("", "0", "10,", "10.5", "92233720368547758,07").forEach {
            assertEquals("input $it", true, isAmountInputAllowed(it))
        }
        listOf("-1", "abc", "1,234", "1.000,00", "92233720368547758,08", "9".repeat(1000)).forEach {
            assertEquals("input $it", false, isAmountInputAllowed(it))
        }
    }

    @Test
    fun moneyParsingUsesExactCentsAndRejectsOverflowAndInvalidAmounts() {
        assertEquals(1000L, parseAmountInCents("10,00"))
        assertEquals(1050L, parseAmountInCents("10.5"))
        assertEquals(1L, parseAmountInCents("0,01"))
        assertEquals(Long.MAX_VALUE, parseAmountInCents("92233720368547758,07"))
        listOf("", "0", "-1", "1,234", "1.000,00", "1,", "92233720368547758,08").forEach {
            assertEquals(null, parseAmountInCents(it))
        }
        assertEquals("R$\u00a01.234,56", formatAmountInReais(123456))
    }
}
