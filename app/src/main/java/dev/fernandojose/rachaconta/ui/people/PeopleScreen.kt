package dev.fernandojose.rachaconta.ui.people

import android.database.sqlite.SQLiteException
import android.text.InputFilter
import android.util.Log
import android.widget.AutoCompleteTextView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.widget.doAfterTextChanged
import dev.fernandojose.rachaconta.R
import dev.fernandojose.rachaconta.data.MAX_NAME_LENGTH
import dev.fernandojose.rachaconta.data.PersonDatabase
import dev.fernandojose.rachaconta.data.RegistrationResult
import dev.fernandojose.rachaconta.data.characterCount
import dev.fernandojose.rachaconta.data.isTextEditAllowed
import dev.fernandojose.rachaconta.ui.theme.RachaContaSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PeopleScreen(database: PersonDatabase, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var name by rememberSaveable { mutableStateOf("") }
    var selectedSuggestion by rememberSaveable { mutableStateOf<String?>(null) }
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var searchError by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var participants by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf(false) }
    var formError by rememberSaveable { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    val requiredMessage = stringResource(R.string.people_name_required)
    val nameTooLong = stringResource(R.string.people_name_too_long, MAX_NAME_LENGTH)
    val duplicateMessage = stringResource(R.string.people_duplicate)
    val saveErrorMessage = stringResource(R.string.people_save_error)
    val successMessage = stringResource(R.string.people_registered)

    LaunchedEffect(database, reload) {
        loading = true
        loadError = false
        try {
            participants = withContext(Dispatchers.IO) { database.listParticipants() }
        } catch (error: SQLiteException) {
            Log.e(TAG, "Erro ao carregar pessoas no rateio", error)
            loadError = true
        } finally {
            loading = false
        }
    }

    LaunchedEffect(database, name, selectedSuggestion) {
        suggestions = emptyList()
        searchError = false
        if (name.isNotBlank() && selectedSuggestion != name) {
            delay(150)
            try {
                suggestions = withContext(Dispatchers.IO) { database.searchPeople(name) }
            } catch (error: SQLiteException) {
                Log.e(TAG, "Erro ao pesquisar sugestões de pessoas", error)
                searchError = true
            }
        }
    }

    Scaffold(
        topBar = { PeopleHeader(onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier =
                Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth().imePadding(),
                contentPadding =
                    androidx.compose.foundation.layout.PaddingValues(
                        horizontal = RachaContaSpacing.screenHorizontal,
                        vertical = RachaContaSpacing.section,
                    ),
                verticalArrangement = Arrangement.spacedBy(RachaContaSpacing.item),
            ) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(RachaContaSpacing.cardContent),
                            verticalArrangement = Arrangement.spacedBy(RachaContaSpacing.small),
                        ) {
                            Text(
                                stringResource(R.string.people_name_label),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            PersonNameField(
                                value = name,
                                enabled = !saving,
                                onRejected = { formError = nameTooLong },
                                onValueChange = {
                                    if (name != it) {
                                        name = it
                                        selectedSuggestion = null
                                        suggestions = emptyList()
                                        searchError = false
                                        formError = null
                                    }
                                },
                            )
                            Text(
                                text = stringResource(R.string.people_suggestions_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (suggestions.isNotEmpty()) {
                                PersonSuggestions(
                                    suggestions = suggestions,
                                    enabled = !saving,
                                    onSelect = {
                                        selectedSuggestion = it
                                        name = it
                                        suggestions = emptyList()
                                        searchError = false
                                        formError = null
                                    },
                                )
                            }
                            if (searchError) {
                                Text(
                                    text = stringResource(R.string.people_search_error),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            formError?.let {
                                Text(
                                    text = it,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            Button(
                                modifier =
                                    Modifier.fillMaxWidth()
                                        .padding(top = RachaContaSpacing.small)
                                        .heightIn(min = 48.dp),
                                enabled = !saving,
                                onClick = {
                                    if (name.isBlank()) {
                                        formError = requiredMessage
                                    } else if (name.trim().characterCount() > MAX_NAME_LENGTH) {
                                        formError = nameTooLong
                                    } else {
                                        val submittedName = name
                                        saving = true
                                        formError = null
                                        scope.launch {
                                            try {
                                                when (
                                                    withContext(Dispatchers.IO) {
                                                        database.registerPerson(submittedName)
                                                    }
                                                ) {
                                                    RegistrationResult.ADDED -> {
                                                        name = ""
                                                        reload++
                                                        scope.launch {
                                                            snackbarHostState.showSnackbar(
                                                                successMessage
                                                            )
                                                        }
                                                    }
                                                    RegistrationResult.ALREADY_REGISTERED ->
                                                        formError = duplicateMessage
                                                }
                                            } catch (error: SQLiteException) {
                                                Log.e(TAG, "Erro ao cadastrar pessoa", error)
                                                formError = saveErrorMessage
                                            } finally {
                                                saving = false
                                            }
                                        }
                                    }
                                },
                            ) {
                                Text(stringResource(R.string.people_register))
                            }
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = RachaContaSpacing.small),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            stringResource(R.string.people_participants),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (!loading && !loadError) {
                            Text(
                                text =
                                    pluralStringResource(
                                        R.plurals.people_count,
                                        participants.size,
                                        participants.size,
                                    ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (loadError) {
                    item {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(RachaContaSpacing.small)
                        ) {
                            Text(
                                stringResource(R.string.people_load_error),
                                color = MaterialTheme.colorScheme.error,
                            )
                            OutlinedButton(onClick = { reload++ }) {
                                Text(stringResource(R.string.people_retry))
                            }
                        }
                    }
                } else if (!loading && participants.isEmpty()) {
                    item {
                        Text(
                            stringResource(R.string.people_empty),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                } else {
                    items(participants, key = { it }) { participant ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier =
                                    Modifier.fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .padding(horizontal = RachaContaSpacing.cardContent),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement =
                                    Arrangement.spacedBy(RachaContaSpacing.medium),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_menu_people),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(participant, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PeopleHeader(onBack: () -> Unit) {
    Column {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .statusBarsPadding()
                    .padding(
                        horizontal = RachaContaSpacing.screenHorizontal,
                        vertical = RachaContaSpacing.small,
                    ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RachaContaSpacing.small),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painterResource(R.drawable.ic_back),
                    contentDescription = stringResource(R.string.people_back),
                )
            }
            Text(stringResource(R.string.people_title), style = MaterialTheme.typography.titleLarge)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun PersonSuggestions(
    suggestions: List<String>,
    enabled: Boolean,
    onSelect: (String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Text(
                    stringResource(R.string.people_suggestions_heading),
                    modifier =
                        Modifier.fillMaxWidth()
                            .padding(
                                horizontal = RachaContaSpacing.medium,
                                vertical = RachaContaSpacing.small,
                            ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(
                modifier = Modifier.heightIn(max = 200.dp).verticalScroll(rememberScrollState())
            ) {
                suggestions.forEachIndexed { index, suggestion ->
                    Surface(
                        onClick = { onSelect(suggestion) },
                        enabled = enabled,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ) {
                        Row(
                            modifier =
                                Modifier.fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .padding(
                                        horizontal = RachaContaSpacing.medium,
                                        vertical = RachaContaSpacing.small,
                                    ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(RachaContaSpacing.small),
                        ) {
                            Text(
                                suggestion,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Icon(
                                painterResource(R.drawable.ic_back),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp).rotate(45f),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    if (index < suggestions.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonNameField(
    value: String,
    enabled: Boolean,
    onRejected: () -> Unit,
    onValueChange: (String) -> Unit,
) {
    val context = LocalContext.current
    val currentValue by rememberUpdatedState(value)
    val currentOnRejected by rememberUpdatedState(onRejected)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val hintColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val hint = stringResource(R.string.people_name_hint)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            factory = {
                AutoCompleteTextView(context).apply {
                    id = android.view.View.generateViewId()
                    threshold = 1
                    setSingleLine(true)
                    textSize = 16f
                    background = null
                    val padding = (12 * resources.displayMetrics.density).toInt()
                    setPadding(padding, 0, padding, 0)
                    setTextColor(textColor)
                    setHintTextColor(hintColor)
                    this.hint = hint
                    filters =
                        arrayOf(
                            InputFilter { source, start, end, dest, dstart, dend ->
                                val proposed =
                                    dest.substring(0, dstart) +
                                        source.subSequence(start, end) +
                                        dest.substring(dend)
                                if (
                                    proposed == currentValue ||
                                        isTextEditAllowed(
                                            dest.toString(),
                                            proposed,
                                            MAX_NAME_LENGTH,
                                        )
                                ) {
                                    null
                                } else {
                                    post { currentOnRejected() }
                                    dest.subSequence(dstart, dend)
                                }
                            }
                        )
                    setText(value, false)
                    doAfterTextChanged { currentOnValueChange(it?.toString().orEmpty()) }
                }
            },
            update = { field ->
                field.isEnabled = enabled
                if (field.text.toString() != value) {
                    field.setText(value, false)
                    field.setSelection(value.length)
                }
            },
        )
    }
}

private const val TAG = "PeopleScreen"
