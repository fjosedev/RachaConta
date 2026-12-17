package dev.fernandojose.rachaconta.ui.main

import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.fernandojose.rachaconta.R
import dev.fernandojose.rachaconta.data.PersonDatabase
import dev.fernandojose.rachaconta.data.formatAmountInReais
import dev.fernandojose.rachaconta.ui.theme.RachaContaSpacing
import dev.fernandojose.rachaconta.ui.theme.RachaContaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class MealSummaryData(
    val totalCents: Long,
    val peopleCount: Int,
    val expenseCount: Int,
)

private sealed interface MealSummaryState {
    data object Loading : MealSummaryState

    data class Ready(val data: MealSummaryData) : MealSummaryState

    data class Error(val message: Int) : MealSummaryState
}

@Composable
fun MainMenuScreen(
    database: PersonDatabase,
    onRegisterPeople: () -> Unit,
    onAddExpense: () -> Unit,
    onSplit: () -> Unit,
) {
    var summary by remember(database) { mutableStateOf<MealSummaryState>(MealSummaryState.Loading) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(database, reload) {
        summary = MealSummaryState.Loading
        try {
            summary =
                withContext(Dispatchers.IO) {
                    val (participants, expenses) = database.loadSplitData()
                    val total =
                        expenses.fold(0L) { sum, expense ->
                            Math.addExact(sum, expense.amountCents)
                        }
                    MealSummaryState.Ready(MealSummaryData(total, participants.size, expenses.size))
                }
        } catch (error: SQLiteException) {
            Log.e(TAG, "Erro ao carregar resumo da mesa", error)
            summary = MealSummaryState.Error(R.string.main_menu_summary_error)
        } catch (error: ArithmeticException) {
            Log.e(TAG, "Total da mesa ultrapassou o limite", error)
            summary = MealSummaryState.Error(R.string.main_menu_summary_overflow)
        }
    }
    MainMenuContent(summary, onRetry = { reload++ }, onRegisterPeople, onAddExpense, onSplit)
}

@Composable
private fun MainMenuContent(
    summary: MealSummaryState,
    onRetry: () -> Unit,
    onRegisterPeople: () -> Unit,
    onAddExpense: () -> Unit,
    onSplit: () -> Unit,
) {
    Scaffold(topBar = { MainMenuHeader() }) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier =
                    Modifier.widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = RachaContaSpacing.screenHorizontal,
                            vertical = RachaContaSpacing.section,
                        ),
                verticalArrangement = Arrangement.spacedBy(RachaContaSpacing.section),
            ) {
                MealSummary(summary, onRetry)
                Column(verticalArrangement = Arrangement.spacedBy(RachaContaSpacing.item)) {
                    Text(
                        text = stringResource(R.string.main_menu_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    MenuOption(
                        title = stringResource(R.string.main_menu_people),
                        description = stringResource(R.string.main_menu_people_description),
                        icon = R.drawable.ic_menu_people,
                        iconBackground = MaterialTheme.colorScheme.surfaceVariant,
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = onRegisterPeople,
                    )
                    MenuOption(
                        title = stringResource(R.string.main_menu_expenses),
                        description = stringResource(R.string.main_menu_expenses_description),
                        icon = R.drawable.ic_menu_expenses,
                        iconBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        onClick = onAddExpense,
                    )
                    MenuOption(
                        title = stringResource(R.string.main_menu_split),
                        description = stringResource(R.string.main_menu_split_description),
                        icon = R.drawable.ic_menu_split,
                        iconBackground = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        highlighted = true,
                        onClick = onSplit,
                    )
                }
            }
        }
    }
}

@Composable
private fun MainMenuHeader() {
    Column {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .statusBarsPadding()
                    .padding(
                        horizontal = RachaContaSpacing.screenHorizontal,
                        vertical = RachaContaSpacing.medium,
                    ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RachaContaSpacing.small),
        ) {
            Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(6.dp)) {
                Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_menu_receipt),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Text(
                    text = stringResource(R.string.main_menu_current_table),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier =
                        Modifier.padding(
                            horizontal = RachaContaSpacing.medium,
                            vertical = RachaContaSpacing.base,
                        ),
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun MealSummary(state: MealSummaryState, onRetry: () -> Unit) {
    val summary = (state as? MealSummaryState.Ready)?.data
    Surface(
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(RachaContaSpacing.cardContent),
            verticalArrangement = Arrangement.spacedBy(RachaContaSpacing.item),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.main_menu_total),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                if (state is MealSummaryState.Loading) {
                    Text(
                        text = stringResource(R.string.main_menu_summary_loading),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text =
                        summary?.let { formatAmountInReais(it.totalCents) }
                            ?: stringResource(R.string.main_menu_amount_unavailable),
                    modifier = Modifier.weight(1f).padding(end = RachaContaSpacing.small),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text =
                            summary?.let {
                                pluralStringResource(
                                    R.plurals.main_menu_people_count,
                                    it.peopleCount,
                                    it.peopleCount,
                                )
                            } ?: stringResource(R.string.main_menu_people_unavailable),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text =
                            summary?.let {
                                pluralStringResource(
                                    R.plurals.main_menu_expenses_count,
                                    it.expenseCount,
                                    it.expenseCount,
                                )
                            } ?: stringResource(R.string.main_menu_expenses_unavailable),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (state is MealSummaryState.Error) {
                Text(
                    text = stringResource(state.message),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.people_retry)) }
            }
        }
    }
}

@Composable
private fun MenuOption(
    title: String,
    description: String,
    @DrawableRes icon: Int,
    iconBackground: Color,
    iconTint: Color,
    onClick: () -> Unit,
    highlighted: Boolean = false,
) {
    val foreground =
        if (highlighted) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurface
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color =
            if (highlighted) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = foreground,
        border =
            if (highlighted) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.heightIn(min = 80.dp).padding(RachaContaSpacing.cardContent),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RachaContaSpacing.medium),
        ) {
            Surface(shape = RoundedCornerShape(6.dp), color = iconBackground) {
                Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        tint = iconTint,
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(RachaContaSpacing.base),
            ) {
                Text(text = title, style = MaterialTheme.typography.titleLarge, color = foreground)
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color =
                        if (highlighted) foreground else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_menu_chevron),
                contentDescription = null,
                tint = foreground,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 884)
@Composable
private fun MainMenuPreview() {
    RachaContaTheme {
        MainMenuContent(
            summary = MealSummaryState.Ready(MealSummaryData(7000, 3, 2)),
            onRetry = {},
            onRegisterPeople = {},
            onAddExpense = {},
            onSplit = {},
        )
    }
}

private const val TAG = "MainMenuScreen"

@Preview(showBackground = true, widthDp = 390, heightDp = 884)
@Composable
private fun MainMenuDarkPreview() {
    RachaContaTheme(darkTheme = true) {
        MainMenuContent(
            summary = MealSummaryState.Ready(MealSummaryData(7000, 3, 2)),
            onRetry = {},
            onRegisterPeople = {},
            onAddExpense = {},
            onSplit = {},
        )
    }
}
