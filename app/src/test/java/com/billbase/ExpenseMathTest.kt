package com.billbase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExpenseMathTest {

    @Test
    fun convertsRupeesIntoPaise() {
        assertEquals(
            10050L,
            ExpenseMath.parseAmount("100.50")!!
        )

        assertEquals(
            10000L,
            ExpenseMath.parseAmount("100")!!
        )
    }

    @Test
    fun rejectsInvalidAmounts() {
        val invalidInputs = listOf(
            "",
            "abc",
            "0",
            "-10",
            "12.345",
            "₹100",
            "1,000",
            "10000001"
        )

        invalidInputs.forEach { input ->
            assertNull(
                "Expected invalid amount: $input",
                ExpenseMath.parseAmount(input)
            )
        }
    }

    @Test
    fun splitsOneHundredRupeesThreeWaysExactly() {
        val shares = ExpenseMath.split(
            amountPaise = 10000L,
            participantIds = listOf(3L, 1L, 2L)
        )

        assertEquals(
            mapOf(
                1L to 3334L,
                2L to 3333L,
                3L to 3333L
            ),
            shares
        )

        assertEquals(
            10000L,
            shares.values.sum()
        )
    }

    @Test
    fun doesNotCountDuplicateParticipantsTwice() {
        val shares = ExpenseMath.split(
            amountPaise = 10000L,
            participantIds = listOf(1L, 1L, 2L)
        )

        assertEquals(
            mapOf(
                1L to 5000L,
                2L to 5000L
            ),
            shares
        )
    }

    @Test
    fun oneParticipantGetsTheEntireShare() {
        val shares = ExpenseMath.split(
            amountPaise = 12345L,
            participantIds = listOf(7L)
        )

        assertEquals(
            mapOf(7L to 12345L),
            shares
        )
    }

    @Test
    fun includesPayersOwnShareWhenSelected() {
        val balances = ExpenseMath.expenseBalances(
            payerId = 1L,
            amountPaise = 90000L,
            participantIds = listOf(1L, 2L, 3L)
        )

        // Member 1 paid ₹900 and owes their own ₹300 share.
        assertEquals(
            mapOf(
                1L to 60000L,
                2L to -30000L,
                3L to -30000L
            ),
            balances
        )

        assertEquals(0L, balances.values.sum())
    }

    @Test
    fun allowsPayerToBeExcludedFromTheSplit() {
        val balances = ExpenseMath.expenseBalances(
            payerId = 1L,
            amountPaise = 90000L,
            participantIds = listOf(2L, 3L)
        )

        assertEquals(
            mapOf(
                1L to 90000L,
                2L to -45000L,
                3L to -45000L
            ),
            balances
        )

        assertEquals(0L, balances.values.sum())
    }

    @Test
    fun splitsOnePaiseWithoutLosingMoney() {
        val shares = ExpenseMath.split(
            amountPaise = 1L,
            participantIds = listOf(1L, 2L, 3L)
        )

        assertEquals(
            mapOf(
                1L to 1L,
                2L to 0L,
                3L to 0L
            ),
            shares
        )

        assertEquals(1L, shares.values.sum())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsAnEmptyParticipantList() {
        ExpenseMath.split(
            amountPaise = 10000L,
            participantIds = emptyList()
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsZeroExpenseAmount() {
        ExpenseMath.split(
            amountPaise = 0L,
            participantIds = listOf(1L)
        )
    }
}