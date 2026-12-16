package dev.fernandojose.rachaconta.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteOpenHelper
import java.text.Normalizer
import java.util.Locale

class PersonDatabase(context: Context, databaseName: String = DATABASE_NAME) :
    SQLiteOpenHelper(context.applicationContext, databaseName, null, 1) {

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
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        throw SQLiteException("Migração do banco não implementada: $oldVersion para $newVersion")
    }

    fun registerPerson(rawName: String): RegistrationResult {
        val name = Normalizer.normalize(rawName.trim(), Normalizer.Form.NFC)
        require(name.isNotEmpty()) { "O nome não pode estar vazio" }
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

    fun listParticipants(): List<String> =
        readableDatabase
            .rawQuery(
                """SELECT todasAsPessoas.nome
           FROM pessoaParaRatear
           INNER JOIN todasAsPessoas ON todasAsPessoas.id = pessoaParaRatear.pessoa_id
           ORDER BY todasAsPessoas.nome_normalizado ASC""",
                null,
            )
            .use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(cursor.getString(0))
                }
            }

    private fun normalizedName(name: String): String =
        Normalizer.normalize(name, Normalizer.Form.NFC).lowercase(Locale.ROOT)

    companion object {
        private const val DATABASE_NAME = "rachaconta.db"

        @Volatile private var instance: PersonDatabase? = null

        fun getInstance(context: Context): PersonDatabase =
            instance
                ?: synchronized(this) {
                    instance ?: PersonDatabase(context.applicationContext).also { instance = it }
                }
    }
}

enum class RegistrationResult {
    ADDED,
    ALREADY_REGISTERED,
}
