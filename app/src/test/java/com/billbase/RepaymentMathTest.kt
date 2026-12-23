package com.billbase

import org.junit.Assert.assertEquals
import org.junit.Test

class RepaymentMathTest {

    // ₹900 expense split equally between three people.
    // Member 1 originally paid the full expense.
    private fun startingBalances(): Map<Long, Long> {
        return mapOf(
            1L to 60000L,
            2L to -30000L,
            3L to -30000L
        )
    }

    @Test
    fun partialRepaymentReducesDebtAndCredit() {
        val updated = RepaymentMath.applyRepayment(
            balances = startingBalances(),
            fromMemberId = 2L,
            toMemberId = 1L,
            amountPaise = 10000L
        )

        assertEquals(
            mapOf(
                1L to 50000L,
                2L to -20000L,
                3L to -30000L
            ),
            updated
        )

        assertEquals(
            50000L,
            RepaymentMath.outstandingPaise(updated)
        )
    }

    @Test
    fun fullRepaymentClearsOneMembersDebt() {
        val updated = RepaymentMath.applyRepayment(
            balances = startingBalances(),
            fromMemberId = 2L,
            toMemberId = 1L,
            amountPaise = 30000L
        )

        assertEquals(
            mapOf(
                1L to 30000L,
                2L to 0L,
                3L to -30000L
            ),
            updated
        )
    }

    @Test
    fun bothRepaymentsSettleTheWholeEvent() {
        val afterFirst = RepaymentMath.applyRepayment(
            balances = startingBalances(),
            fromMemberId = 2L,
            toMemberId = 1L,
            amountPaise = 30000L
        )

        val afterSecond = RepaymentMath.applyRepayment(
            balances = afterFirst,
            fromMemberId = 3L,
            toMemberId = 1L,
            amountPaise = 30000L
        )

        assertEquals(
            mapOf(
                1L to 0L,
                2L to 0L,
                3L to 0L
            ),
            afterSecond
        )

        assertEquals(
            0L,
            RepaymentMath.outstandingPaise(afterSecond)
        )
    }

    @Test
    fun originalBalancesAreNotChanged() {
        val original = startingBalances()

        RepaymentMath.applyRepayment(
            balances = original,
            fromMemberId = 2L,
            toMemberId = 1L,
            amountPaise = 30000L
        )

        assertEquals(
            startingBalances(),
            original
        )
    }

    @Test
    fun overpaymentIsRecordedWithoutSilentlyCappingIt() {
        val updated = RepaymentMath.applyRepayment(
            balances = mapOf(
                1L to 10000L,
                2L to -10000L
            ),
            fromMemberId = 2L,
            toMemberId = 1L,
            amountPaise = 12000L
        )

        assertEquals(
            mapOf(
                1L to -2000L,
                2L to 2000L
            ),
            updated
        )

        assertEquals(
            2000L,
            RepaymentMath.outstandingPaise(updated)
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsRepaymentToTheSamePerson() {
        RepaymentMath.applyRepayment(
            balances = startingBalances(),
            fromMemberId = 2L,
            toMemberId = 2L,
            amountPaise = 10000L
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsZeroAmount() {
        RepaymentMath.applyRepayment(
            balances = startingBalances(),
            fromMemberId = 2L,
            toMemberId = 1L,
            amountPaise = 0L
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMemberMissingFromTheEvent() {
        RepaymentMath.applyRepayment(
            balances = startingBalances(),
            fromMemberId = 99L,
            toMemberId = 1L,
            amountPaise = 10000L
        )
    }
}