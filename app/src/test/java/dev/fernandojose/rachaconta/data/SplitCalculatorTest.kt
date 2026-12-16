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
    fun assignmentExampleCombinesSharedAndIndividualExpenses() {
        val maria = Participant(1, "Maria da Silva")
        val jose = Participant(2, "José Pereira")
        val pedro = Participant(3, "Pedro Lima")
        val result =
            calculateSplit(
                listOf(maria, jose, pedro),
                listOf(expense(1, 4500), expense(2, 1500), expense(3, 1000, jose.id)),
            )
        assertEquals(7000L, result.totalCents)
        assertEquals(6000L, result.sharedCents)
        assertEquals(
            mapOf("Maria da Silva" to 2000L, "José Pereira" to 3000L, "Pedro Lima" to 2000L),
            result.shares.associate { it.participant.name to it.totalCents },
        )
    }

    @Test
    fun twoRemainingCentsGoToFirstTwoParticipantsAlphabetically() {
        val result = calculateSplit(listOf(bruno, andre, ana), listOf(expense(1, 1001)))
        assertEquals(listOf(ana, andre, bruno), result.shares.map { it.participant })
        assertEquals(listOf(334L, 334L, 333L), result.shares.map { it.sharedCents })
        assertEquals(result.totalCents, result.shares.sumOf { it.totalCents })
    }

    @Test
    fun individualOnlyExpensesAreChargedExclusivelyToTheirOwners() {
        val result =
            calculateSplit(
                listOf(bruno, andre, ana),
                listOf(expense(1, 300, ana.id), expense(2, 700, bruno.id), expense(3, 150, ana.id)),
            )
        assertEquals(0L, result.sharedCents)
        assertEquals(1150L, result.totalCents)
        assertEquals(listOf(450L, 0L, 700L), result.shares.map { it.totalCents })
    }

    @Test
    fun maximumTotalCanBeDistributedWithoutOverflow() {
        val shared = Long.MAX_VALUE - 100
        val result =
            calculateSplit(
                listOf(bruno, ana),
                listOf(expense(1, shared), expense(2, 100, ana.id)),
            )
        assertEquals(Long.MAX_VALUE, result.totalCents)
        assertEquals(shared / 2 + 101, result.shares[0].totalCents)
        assertEquals(shared / 2, result.shares[1].totalCents)
        assertEquals(Long.MAX_VALUE, result.shares.sumOf { it.totalCents })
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
