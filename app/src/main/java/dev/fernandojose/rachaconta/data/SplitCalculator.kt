package dev.fernandojose.rachaconta.data

import java.text.Collator
import java.util.Locale

data class ParticipantShare(
    val participant: Participant,
    val sharedCents: Long,
    val individualCents: Long,
    val totalCents: Long,
)

data class SplitResult(
    val totalCents: Long,
    val sharedCents: Long,
    val shares: List<ParticipantShare>,
)

class InvalidSplitDataException(message: String) : Exception(message)

fun calculateSplit(participants: List<Participant>, expenses: List<Expense>): SplitResult {
    if (participants.isEmpty())
        throw InvalidSplitDataException("Não há participantes para o rateio")
    if (participants.map { it.id }.toSet().size != participants.size) {
        throw InvalidSplitDataException("Participantes duplicados no rateio")
    }
    val collator = Collator.getInstance(Locale.forLanguageTag("pt-BR"))
    val ordered = participants.sortedWith { first, second ->
        val byName = collator.compare(first.name, second.name)
        if (byName != 0) byName else first.id.compareTo(second.id)
    }
    val individualAmounts = participants.associate { it.id to 0L }.toMutableMap()
    var sharedTotal = 0L
    var total = 0L
    for (expense in expenses) {
        if (expense.amountCents <= 0) throw InvalidSplitDataException("Despesa com valor inválido")
        total = Math.addExact(total, expense.amountCents)
        val participantId = expense.participantId
        if (participantId == null) {
            sharedTotal = Math.addExact(sharedTotal, expense.amountCents)
        } else {
            val current =
                individualAmounts[participantId]
                    ?: throw InvalidSplitDataException("Despesa vinculada a pessoa fora do rateio")
            individualAmounts[participantId] = Math.addExact(current, expense.amountCents)
        }
    }
    val base = sharedTotal / ordered.size
    val remaining = sharedTotal % ordered.size
    val shares = ordered.mapIndexed { index, participant ->
        val shared = base + if (index.toLong() < remaining) 1 else 0
        val individual = individualAmounts.getValue(participant.id)
        ParticipantShare(participant, shared, individual, Math.addExact(shared, individual))
    }
    return SplitResult(total, sharedTotal, shares)
}
