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
}
