package dev.fernandojose.rachaconta.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteOpenHelper
import java.text.Normalizer
import java.util.Locale

class PersonDatabase(context: Context, databaseName: String = DATABASE_NAME) :
    SQLiteOpenHelper(context.applicationContext, databaseName, null, DATABASE_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE todasAsPessoas (
                id INTEGER PRIMARY KEY,
                nome TEXT NOT NULL,
                nome_normalizado TEXT NOT NULL UNIQUE
            )"""
        )
        db.execSQL(
            """CREATE TABLE pessoaParaRatear (
                pessoa_id INTEGER PRIMARY KEY REFERENCES todasAsPessoas(id)
            )"""
        )
        createExpensesTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion == 1 && newVersion == 2) {
            createExpensesTable(db)
        } else {
            throw SQLiteException(
                "Migração do banco não implementada: $oldVersion para $newVersion"
            )
        }
    }

    private fun createExpensesTable(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE despesas (
                id INTEGER PRIMARY KEY,
                descricao TEXT NOT NULL CHECK(length(trim(descricao)) > 0),
                valor_centavos INTEGER NOT NULL CHECK(valor_centavos > 0),
                pessoa_id INTEGER REFERENCES pessoaParaRatear(pessoa_id)
            )"""
        )
    }

    fun registerPerson(rawName: String): RegistrationResult {
        val name = Normalizer.normalize(rawName.trim(), Normalizer.Form.NFC)
        require(name.isNotEmpty()) { "O nome não pode estar vazio" }
        require(name.characterCount() <= MAX_NAME_LENGTH) { "O nome excede o limite de caracteres" }
        val key = normalizedName(name)
        val db = writableDatabase
        db.beginTransaction()
        try {
            val person =
                ContentValues().apply {
                    put("nome", name)
                    put("nome_normalizado", key)
                }
            db.insertWithOnConflict("todasAsPessoas", null, person, SQLiteDatabase.CONFLICT_IGNORE)
            val personId =
                db.query(
                        "todasAsPessoas",
                        arrayOf("id"),
                        "nome_normalizado = ?",
                        arrayOf(key),
                        null,
                        null,
                        null,
                    )
                    .use { cursor ->
                        if (!cursor.moveToFirst())
                            throw SQLiteException("Pessoa não encontrada após cadastro")
                        cursor.getLong(0)
                    }
            val participant = ContentValues().apply { put("pessoa_id", personId) }
            val inserted =
                db.insertWithOnConflict(
                    "pessoaParaRatear",
                    null,
                    participant,
                    SQLiteDatabase.CONFLICT_IGNORE,
                ) != -1L
            db.setTransactionSuccessful()
            return if (inserted) RegistrationResult.ADDED else RegistrationResult.ALREADY_REGISTERED
        } finally {
            db.endTransaction()
        }
    }

    fun searchPeople(query: String): List<String> {
        val key = normalizedName(query.trim())
        if (key.isEmpty()) return emptyList()
        val escaped = key.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
        return readableDatabase
            .query(
                "todasAsPessoas",
                arrayOf("nome"),
                "nome_normalizado LIKE ? ESCAPE '\\'",
                arrayOf("$escaped%"),
                null,
                null,
                "nome_normalizado ASC",
            )
            .use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(cursor.getString(0))
                }
            }
    }

    fun listParticipants(): List<String> = listParticipantDetails().map { it.name }

    fun listParticipantDetails(): List<Participant> =
        readableDatabase
            .rawQuery(
                """SELECT todasAsPessoas.id, todasAsPessoas.nome
           FROM pessoaParaRatear
           INNER JOIN todasAsPessoas ON todasAsPessoas.id = pessoaParaRatear.pessoa_id
           ORDER BY todasAsPessoas.nome_normalizado ASC""",
                null,
            )
            .use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(
                        Participant(cursor.getLong(0), cursor.getString(1))
                    )
                }
            }

    fun addExpense(description: String, amountCents: Long, participantId: Long?): Long {
        val cleanDescription = description.trim()
        require(cleanDescription.isNotEmpty()) { "A descrição não pode estar vazia" }
        require(cleanDescription.characterCount() <= MAX_DESCRIPTION_LENGTH) {
            "A descrição excede o limite de caracteres"
        }
        require(amountCents > 0) { "O valor deve ser positivo" }
        val values =
            ContentValues().apply {
                put("descricao", cleanDescription)
                put("valor_centavos", amountCents)
                if (participantId == null) putNull("pessoa_id") else put("pessoa_id", participantId)
            }
        return writableDatabase.insertOrThrow("despesas", null, values)
    }

    fun listExpenses(): List<Expense> =
        readableDatabase
            .rawQuery(
                """SELECT d.id, d.descricao, d.valor_centavos, d.pessoa_id, p.nome
               FROM despesas d
               LEFT JOIN todasAsPessoas p ON p.id = d.pessoa_id
               ORDER BY d.id DESC""",
                null,
            )
            .use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(
                            Expense(
                                id = cursor.getLong(0),
                                description = cursor.getString(1),
                                amountCents = cursor.getLong(2),
                                participantId = if (cursor.isNull(3)) null else cursor.getLong(3),
                                participantName =
                                    if (cursor.isNull(4)) null else cursor.getString(4),
                            )
                        )
                    }
                }
            }

    fun loadSplitData(): Pair<List<Participant>, List<Expense>> {
        val db = readableDatabase
        db.beginTransactionNonExclusive()
        try {
            val result = listParticipantDetails() to listExpenses()
            db.setTransactionSuccessful()
            return result
        } finally {
            db.endTransaction()
        }
    }

    private fun normalizedName(name: String): String =
        Normalizer.normalize(name, Normalizer.Form.NFC).lowercase(Locale.ROOT)

    companion object {
        private const val DATABASE_NAME = "rachaconta.db"
        private const val DATABASE_VERSION = 2

        @Volatile private var instance: PersonDatabase? = null

        fun getInstance(context: Context): PersonDatabase =
            instance
                ?: synchronized(this) {
                    instance ?: PersonDatabase(context.applicationContext).also { instance = it }
                }
    }
}

data class Participant(val id: Long, val name: String)

data class Expense(
    val id: Long,
    val description: String,
    val amountCents: Long,
    val participantId: Long?,
    val participantName: String?,
)

enum class RegistrationResult {
    ADDED,
    ALREADY_REGISTERED,
}
