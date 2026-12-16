package dev.fernandojose.rachaconta.ui.people

import android.content.Context
import android.database.sqlite.SQLiteException
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Filter
import android.widget.Filterable
import android.widget.TextView
import dev.fernandojose.rachaconta.data.PersonDatabase

internal class PersonSuggestionsAdapter(
    private val context: Context,
    private val database: PersonDatabase,
    private val textColor: Int,
    private val onSearchError: () -> Unit,
) : BaseAdapter(), Filterable {
    private var suggestions: List<String> = emptyList()
    private val padding = (16 * context.resources.displayMetrics.density).toInt()
    private val itemMinHeight = (48 * context.resources.displayMetrics.density).toInt()

    private val nameFilter =
        object : Filter() {
            override fun performFiltering(constraint: CharSequence?): FilterResults {
                val result =
                    try {
                        SearchResult.Names(database.searchPeople(constraint?.toString().orEmpty()))
                    } catch (error: SQLiteException) {
                        Log.e(TAG, "Erro ao pesquisar sugestões de pessoas", error)
                        SearchResult.Failure
                    }
                return FilterResults().apply {
                    values = result
                    count = if (result is SearchResult.Names) result.names.size else 0
                }
            }

            override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
                when (val result = results?.values) {
                    is SearchResult.Names -> suggestions = result.names
                    SearchResult.Failure -> {
                        suggestions = emptyList()
                        onSearchError()
                    }
                    else -> {
                        suggestions = emptyList()
                        Log.e(TAG, "Resultado inesperado na pesquisa de sugestões")
                        onSearchError()
                    }
                }
                notifyDataSetChanged()
            }

            override fun convertResultToString(resultValue: Any?): CharSequence =
                requireNotNull(resultValue as? String) { "Sugestão de pessoa inválida" }
        }

    override fun getFilter(): Filter = nameFilter

    override fun getCount(): Int = suggestions.size

    override fun getItem(position: Int): String = suggestions[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view =
            convertView as? TextView
                ?: TextView(context).apply {
                    setPadding(padding, 0, padding, 0)
                    minHeight = itemMinHeight
                    gravity = Gravity.CENTER_VERTICAL
                    textSize = 16f
                    setTextColor(textColor)
                }
        view.text = getItem(position)
        return view
    }

    private sealed interface SearchResult {
        data class Names(val names: List<String>) : SearchResult

        data object Failure : SearchResult
    }

    private companion object {
        const val TAG = "PersonSuggestions"
    }
}
