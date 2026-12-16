package dev.fernandojose.rachaconta.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SplitCalculatorTest {
    private val ana = Participant(2, "Ana")
    private val andre = Participant(3, "André")
    private val bruno = Participant(1, "Bruno")

    private fun expense(id: Long, cents: Long, participantId: Long? = null) =
        Expense(id, "Despesa", cents, participantId, null)

    @Test
    fun sharedAmountsAreAggregatedAndRemainderGoesInAlphabeticalOrder() {
        val result =
            calculateSplit(
                listOf(bruno, andre, ana),
                listOf(
                    expense(1, 999),
                    expense(2, 1),
                    expense(3, 125, ana.id),
                    expense(4, 75, ana.id),
                ),
            )
        assertEquals(1200L, result.totalCents)
        assertEquals(1000L, result.sharedCents)
        assertEquals(
            listOf(
                ParticipantShare(ana, 334, 200, 534),
                ParticipantShare(andre, 333, 0, 333),
                ParticipantShare(bruno, 333, 0, 333),
            ),
            result.shares,
        )
        assertEquals(result.totalCents, result.shares.sumOf { it.totalCents })
    }

    @Test
    fun singleCentAndIndividualExpenseLeaveOtherParticipantsAtZero() {
        val result =
            calculateSplit(
                listOf(bruno, ana, andre),
                listOf(expense(1, 1), expense(2, 50, bruno.id)),
            )
        assertEquals(listOf(1L, 0L, 50L), result.shares.map { it.totalCents })
        assertEquals(51L, result.totalCents)
    }

    @Test
    fun emptyExpensesAndSingleParticipantAreHandled() {
        val empty = calculateSplit(listOf(ana), emptyList())
        assertEquals(0L, empty.totalCents)
        assertEquals(0L, empty.shares.single().totalCents)
        val result = calculateSplit(listOf(ana), listOf(expense(1, Long.MAX_VALUE)))
        assertEquals(Long.MAX_VALUE, result.shares.single().totalCents)
    }

    @Test
    fun addingParticipantRecalculatesPastSharedExpenses() {
        val expenses = listOf(expense(1, 1000), expense(2, 200, ana.id))
        val before = calculateSplit(listOf(ana), expenses)
        val after = calculateSplit(listOf(ana, bruno), expenses)
        assertEquals(1200L, before.shares.single().totalCents)
        assertEquals(listOf(700L, 500L), after.shares.map { it.totalCents })
    }

    @Test
    fun invalidDataAndOverflowAreRejected() {
        assertThrows(InvalidSplitDataException::class.java) {
            calculateSplit(emptyList(), emptyList())
        }
        assertThrows(InvalidSplitDataException::class.java) {
            calculateSplit(listOf(ana, ana), emptyList())
        }
        assertThrows(InvalidSplitDataException::class.java) {
            calculateSplit(listOf(ana), listOf(expense(1, 0)))
        }
        assertThrows(InvalidSplitDataException::class.java) {
            calculateSplit(listOf(ana), listOf(expense(1, 5, bruno.id)))
        }
        assertThrows(ArithmeticException::class.java) {
            calculateSplit(listOf(ana, bruno), listOf(expense(1, Long.MAX_VALUE), expense(2, 1)))
        }
    }
}
