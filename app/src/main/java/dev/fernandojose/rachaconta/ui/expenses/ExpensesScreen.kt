package dev.fernandojose.rachaconta.ui.expenses

import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.fernandojose.rachaconta.R
import dev.fernandojose.rachaconta.data.Expense
import dev.fernandojose.rachaconta.data.MAX_DESCRIPTION_LENGTH
import dev.fernandojose.rachaconta.data.Participant
import dev.fernandojose.rachaconta.data.PersonDatabase
import dev.fernandojose.rachaconta.data.characterCount
import dev.fernandojose.rachaconta.data.formatAmountInReais
import dev.fernandojose.rachaconta.data.isAmountInputAllowed
import dev.fernandojose.rachaconta.data.isTextEditAllowed
import dev.fernandojose.rachaconta.data.parseAmountInCents
import dev.fernandojose.rachaconta.ui.theme.RachaContaSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ExpensesScreen(
    database: PersonDatabase,
    onBack: () -> Unit,
    @StringRes backLabelRes: Int = R.string.people_back,
) {
    BackHandler(onBack = onBack)
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var description by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var shared by rememberSaveable { mutableStateOf(false) }
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var formError by rememberSaveable { mutableStateOf<String?>(null) }
    var descriptionEditError by rememberSaveable { mutableStateOf(false) }
    var amountEditError by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf(false) }
    var participants by remember { mutableStateOf<List<Participant>>(emptyList()) }
    var expenses by remember { mutableStateOf<List<Expense>>(emptyList()) }
    var reload by remember { mutableIntStateOf(0) }
    val descriptionRequired = stringResource(R.string.expenses_description_required)
    val descriptionTooLong =
        stringResource(R.string.expenses_description_too_long, MAX_DESCRIPTION_LENGTH)
    val amountInputError = stringResource(R.string.expenses_amount_input_error)
    val invalidAmount = stringResource(R.string.expenses_invalid_amount)
    val personRequired = stringResource(R.string.expenses_person_required)
    val saveError = stringResource(R.string.expenses_save_error)
    val savedMessage = stringResource(R.string.expenses_saved)

    LaunchedEffect(database, reload) {
        loading = true
        loadError = false
        try {
            val result =
                withContext(Dispatchers.IO) {
                    database.listParticipantDetails() to database.listExpenses()
                }
            participants = result.first
            expenses = result.second
        } catch (error: SQLiteException) {
            Log.e(TAG, "Erro ao carregar despesas e participantes", error)
            loadError = true
        } finally {
            loading = false
        }
    }

    Scaffold(
        topBar = { ExpensesHeader(onBack, backLabelRes) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { innerPadding ->
        Box(
            modifier =
                Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth().imePadding(),
                contentPadding =
                    PaddingValues(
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
                            OutlinedTextField(
                                value = description,
                                onValueChange = {
                                    if (it != description) {
                                        if (
                                            isTextEditAllowed(
                                                description,
                                                it,
                                                MAX_DESCRIPTION_LENGTH,
                                            )
                                        ) {
                                            description = it
                                            descriptionEditError = false
                                            formError = null
                                        } else {
                                            descriptionEditError = true
                                        }
                                    }
                                },
                                isError = descriptionEditError,
                                supportingText =
                                    if (descriptionEditError) ({ Text(descriptionTooLong) })
                                    else null,
                                label = { Text(stringResource(R.string.expenses_description)) },
                                placeholder = {
                                    Text(stringResource(R.string.expenses_description_hint))
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                enabled = !saving,
                            )
                            OutlinedTextField(
                                value = amount,
                                onValueChange = {
                                    if (it != amount) {
                                        if (isAmountInputAllowed(it)) {
                                            amount = it
                                            amountEditError = false
                                            formError = null
                                        } else {
                                            amountEditError = true
                                        }
                                    }
                                },
                                isError = amountEditError,
                                supportingText =
                                    if (amountEditError) ({ Text(amountInputError) }) else null,
                                label = { Text(stringResource(R.string.expenses_amount)) },
                                placeholder = {
                                    Text(stringResource(R.string.expenses_amount_hint))
                                },
                                prefix = { Text(stringResource(R.string.expenses_amount_prefix)) },
                                keyboardOptions =
                                    KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                enabled = !saving,
                            )
                            Row(
                                modifier =
                                    Modifier.fillMaxWidth()
                                        .toggleable(
                                            value = shared,
                                            enabled = !saving,
                                            role = Role.Checkbox,
                                            onValueChange = {
                                                shared = it
                                                formError = null
                                            },
                                        ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = shared,
                                    onCheckedChange = null,
                                    enabled = !saving,
                                )
                                Text(stringResource(R.string.expenses_shared))
                            }
                            if (shared) {
                                Text(
                                    stringResource(R.string.expenses_shared_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                Text(
                                    stringResource(R.string.expenses_payer),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                ParticipantPicker(
                                    participants = participants,
                                    selectedId = selectedId,
                                    enabled =
                                        !saving &&
                                            !loading &&
                                            !loadError &&
                                            participants.isNotEmpty(),
                                    onSelect = {
                                        selectedId = it
                                        formError = null
                                    },
                                )
                                Text(
                                    stringResource(
                                        if (!loading && !loadError && participants.isEmpty())
                                            R.string.expenses_no_people
                                        else R.string.expenses_individual_hint
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            formError?.let {
                                Text(
                                    it,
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
                                    val cents = parseAmountInCents(amount)
                                    val participantId = if (shared) null else selectedId
                                    when {
                                        description.isBlank() -> formError = descriptionRequired
                                        description.trim().characterCount() >
                                            MAX_DESCRIPTION_LENGTH -> formError = descriptionTooLong
                                        cents == null -> formError = invalidAmount
                                        !shared &&
                                            (loading ||
                                                loadError ||
                                                participants.none { it.id == participantId }) ->
                                            formError = personRequired
                                        else -> {
                                            val submittedDescription = description
                                            saving = true
                                            formError = null
                                            scope.launch {
                                                try {
                                                    withContext(Dispatchers.IO) {
                                                        database.addExpense(
                                                            submittedDescription,
                                                            cents,
                                                            participantId,
                                                        )
                                                    }
                                                    description = ""
                                                    amount = ""
                                                    descriptionEditError = false
                                                    amountEditError = false
                                                    reload++
                                                    scope.launch {
                                                        snackbar.showSnackbar(savedMessage)
                                                    }
                                                } catch (error: SQLiteException) {
                                                    Log.e(TAG, "Erro ao adicionar despesa", error)
                                                    formError = saveError
                                                } finally {
                                                    saving = false
                                                }
                                            }
                                        }
                                    }
                                },
                            ) {
                                Text(stringResource(R.string.expenses_add))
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
                            stringResource(R.string.expenses_list),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (!loading && !loadError) {
                            Text(
                                pluralStringResource(
                                    R.plurals.expenses_count,
                                    expenses.size,
                                    expenses.size,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
                when {
                    loading -> item { Text(stringResource(R.string.expenses_loading)) }
                    loadError ->
                        item {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(RachaContaSpacing.small)
                            ) {
                                Text(
                                    stringResource(R.string.expenses_load_error),
                                    color = MaterialTheme.colorScheme.error,
                                )
                                OutlinedButton(onClick = { reload++ }) {
                                    Text(stringResource(R.string.people_retry))
                                }
                            }
                        }
                    expenses.isEmpty() -> item { Text(stringResource(R.string.expenses_empty)) }
                    else -> items(expenses, key = { it.id }) { expense -> ExpenseItem(expense) }
                }
            }
        }
    }
}

@Composable
private fun ParticipantPicker(
    participants: List<Participant>,
    selectedId: Long?,
    enabled: Boolean,
    onSelect: (Long) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { expanded = true },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                participants.firstOrNull { it.id == selectedId }?.name
                    ?: stringResource(R.string.expenses_select_person)
            )
        }
        DropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
            participants.forEach { participant ->
                DropdownMenuItem(
                    text = { Text(participant.name) },
                    onClick = {
                        onSelect(participant.id)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun ExpenseItem(expense: Expense) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(RachaContaSpacing.cardContent),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RachaContaSpacing.medium),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(expense.description, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (expense.participantId == null) stringResource(R.string.expenses_shared)
                    else
                        stringResource(
                            R.string.expenses_paid_by,
                            expense.participantName.orEmpty(),
                        ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                formatAmountInReais(expense.amountCents),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun ExpensesHeader(onBack: () -> Unit, @StringRes backLabelRes: Int) {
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
                    contentDescription = stringResource(backLabelRes),
                )
            }
            Text(
                stringResource(R.string.expenses_title),
                style = MaterialTheme.typography.titleLarge,
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

private const val TAG = "ExpensesScreen"
