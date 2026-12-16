package dev.fernandojose.rachaconta.ui.split

import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.fernandojose.rachaconta.R
import dev.fernandojose.rachaconta.data.InvalidSplitDataException
import dev.fernandojose.rachaconta.data.ParticipantShare
import dev.fernandojose.rachaconta.data.PersonDatabase
import dev.fernandojose.rachaconta.data.SplitResult
import dev.fernandojose.rachaconta.data.calculateSplit
import dev.fernandojose.rachaconta.data.formatAmountInReais
import dev.fernandojose.rachaconta.ui.theme.RachaContaMonoStyles
import dev.fernandojose.rachaconta.ui.theme.RachaContaSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private sealed interface SplitState {
    data object Loading : SplitState

    data object NoPeople : SplitState

    data object NoExpenses : SplitState

    data class Ready(val result: SplitResult) : SplitState

    data class Error(val message: Int) : SplitState
}

@Composable
fun SplitScreen(database: PersonDatabase, onBack: () -> Unit, onAddExpense: () -> Unit) {
    BackHandler(onBack = onBack)
    var state by remember(database) { mutableStateOf<SplitState>(SplitState.Loading) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(database, reload) {
        state = SplitState.Loading
        try {
            state =
                withContext(Dispatchers.IO) {
                    val (participants, expenses) = database.loadSplitData()
                    when {
                        participants.isEmpty() -> SplitState.NoPeople
                        expenses.isEmpty() -> SplitState.NoExpenses
                        else -> SplitState.Ready(calculateSplit(participants, expenses))
                    }
                }
        } catch (error: SQLiteException) {
            Log.e(TAG, "Erro ao carregar dados do rateio", error)
            state = SplitState.Error(R.string.split_load_error)
        } catch (error: ArithmeticException) {
            Log.e(TAG, "Total do rateio ultrapassou o limite", error)
            state = SplitState.Error(R.string.split_overflow_error)
        } catch (error: InvalidSplitDataException) {
            Log.e(TAG, "Dados inconsistentes no rateio", error)
            state = SplitState.Error(R.string.split_data_error)
        }
    }

    Scaffold(topBar = { SplitHeader(onBack) }) { innerPadding ->
        Box(
            modifier =
                Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val currentState = state
            LazyColumn(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                contentPadding =
                    PaddingValues(
                        horizontal = RachaContaSpacing.screenHorizontal,
                        vertical = RachaContaSpacing.section,
                    ),
            ) {
                when (currentState) {
                    SplitState.Loading -> item { Text(stringResource(R.string.split_loading)) }
                    SplitState.NoPeople -> item { Text(stringResource(R.string.split_no_people)) }
                    SplitState.NoExpenses ->
                        item { Text(stringResource(R.string.split_no_expenses)) }
                    is SplitState.Error ->
                        item {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(RachaContaSpacing.small)
                            ) {
                                Text(
                                    stringResource(currentState.message),
                                    color = MaterialTheme.colorScheme.error,
                                )
                                OutlinedButton(onClick = { reload++ }) {
                                    Text(stringResource(R.string.people_retry))
                                }
                            }
                        }
                    is SplitState.Ready -> {
                        item {
                            SplitSummary(currentState.result)
                            Text(
                                stringResource(R.string.split_per_person),
                                style = MaterialTheme.typography.titleLarge,
                                modifier =
                                    Modifier.padding(
                                        top = RachaContaSpacing.section,
                                        bottom = RachaContaSpacing.small,
                                    ),
                            )
                        }
                        itemsIndexed(
                            currentState.result.shares,
                            key = { _, share -> share.participant.id },
                        ) { index, share ->
                            ShareCard(
                                share = share,
                                first = index == 0,
                                last = index == currentState.result.shares.lastIndex,
                                alternate = index % 2 == 1,
                            )
                        }
                    }
                }
                if (
                    currentState is SplitState.Ready ||
                        currentState == SplitState.NoPeople ||
                        currentState == SplitState.NoExpenses
                ) {
                    item {
                        OutlinedButton(
                            onClick = onAddExpense,
                            modifier =
                                Modifier.fillMaxWidth()
                                    .padding(top = RachaContaSpacing.section)
                                    .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(stringResource(R.string.split_add_expense))
                        }
                    }
                }
                if (currentState is SplitState.Ready) {
                    item {
                        Text(
                            stringResource(R.string.split_rounding),
                            modifier = Modifier.padding(top = RachaContaSpacing.medium),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitSummary(result: SplitResult) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(RachaContaSpacing.cardContent),
            verticalArrangement = Arrangement.spacedBy(RachaContaSpacing.medium),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.split_total),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    formatAmountInReais(result.totalCents),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End,
                    style = RachaContaMonoStyles.MonoLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(RachaContaSpacing.medium),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.split_shared_total, result.shares.size),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        formatAmountInReais(result.sharedCents),
                        style = RachaContaMonoStyles.MonoMedium,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.split_individual_total),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        formatAmountInReais(result.totalCents - result.sharedCents),
                        style = RachaContaMonoStyles.MonoMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun ShareCard(share: ParticipantShare, first: Boolean, last: Boolean, alternate: Boolean) {
    val corner = 8.dp
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape =
            RoundedCornerShape(
                topStart = if (first) corner else 0.dp,
                topEnd = if (first) corner else 0.dp,
                bottomStart = if (last) corner else 0.dp,
                bottomEnd = if (last) corner else 0.dp,
            ),
        color =
            if (alternate) MaterialTheme.colorScheme.surfaceContainerLow
            else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .padding(RachaContaSpacing.cardContent),
            horizontalArrangement = Arrangement.spacedBy(RachaContaSpacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(share.participant.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    when {
                        share.sharedCents > 0 && share.individualCents > 0 ->
                            stringResource(
                                R.string.split_share_breakdown,
                                formatAmountInReais(share.sharedCents),
                                formatAmountInReais(share.individualCents),
                            )
                        share.individualCents > 0 ->
                            stringResource(
                                R.string.split_individual_only,
                                formatAmountInReais(share.individualCents),
                            )
                        share.sharedCents > 0 -> stringResource(R.string.split_shared_only)
                        else -> stringResource(R.string.split_no_charges)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                formatAmountInReais(share.totalCents),
                modifier = Modifier.weight(1f, fill = false),
                textAlign = TextAlign.End,
                style = RachaContaMonoStyles.MonoLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun SplitHeader(onBack: () -> Unit) {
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
            Surface(
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        painterResource(R.drawable.ic_back),
                        contentDescription = stringResource(R.string.people_back),
                    )
                }
            }
            Text(stringResource(R.string.split_title), style = MaterialTheme.typography.titleLarge)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

private const val TAG = "SplitScreen"
