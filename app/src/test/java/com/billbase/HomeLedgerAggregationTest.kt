package com.billbase

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeLedgerMathTest {

    private fun bill(
        id: Long,
        eventId: Long,
        payerId: Long,
        amount: Long,
        shares: Map<Long, Long>
    ): BillWithShares {
        return BillWithShares(
            bill = BillEntity(
                id = id,
                eventId = eventId,
                payerId = payerId,
                amountPaise = amount
            ),
            shares = shares.map { (memberId, amt) ->
                BillShareEntity(billId = id, memberId = memberId, amountPaise = amt)
            }
        )
    }

    @Test
    fun emptyInputGivesZeroTotals() {
        val result = HomeLedgerMath.aggregate(emptyList(), emptyList())
        assertEquals(emptyMap<Long, Long>(), result.balances)
        assertEquals(emptyMap<Long, Long>(), result.eventSpends)
        assertEquals(0L, result.totalUnsettled)
    }

    @Test
    fun singleBillThreeWaySplit() {
        val bills = listOf(
            bill(
                id = 1, eventId = 10, payerId = 1, amount = 90000,
                shares = mapOf(1L to 30000L, 2L to 30000L, 3L to 30000L)
            )
        )
        val result = HomeLedgerMath.aggregate(bills, emptyList())

        assertEquals(60000L, result.balances[1L])
        assertEquals(-30000L, result.balances[2L])
        assertEquals(-30000L, result.balances[3L])
        assertEquals(60000L, result.totalUnsettled)
        assertEquals(90000L, result.eventSpends[10L])
    }

    @Test
    fun repaymentReducesUnsettled() {
        val bills = listOf(
            bill(
                id = 1, eventId = 10, payerId = 1, amount = 90000,
                shares = mapOf(1L to 30000L, 2L to 30000L, 3L to 30000L)
            )
        )
        val payments = listOf(
            PaymentEntity(
                id = 1, eventId = 10,
                fromMemberId = 2, toMemberId = 1,
                amountPaise = 30000
            )
        )
        val result = HomeLedgerMath.aggregate(bills, payments)

        assertEquals(30000L, result.balances[1L])
        assertEquals(0L, result.balances[2L])
        assertEquals(-30000L, result.balances[3L])
        assertEquals(30000L, result.totalUnsettled)
        assertEquals(90000L, result.eventSpends[10L])  // unchanged
    }

    @Test
    fun crossEventBalancesAreNotNettedForTotalUnsettled() {
        // Event 10: member 1 is owed 300 by member 2.
        // Event 20: member 2 is owed 500 by member 1.
        // Member 1 net across events = -200 (debtor).
        // But totalUnsettled counts positive balances per event:
        //   event 10 → 300 credit to member 1
        //   event 20 → 500 credit to member 2
        // So totalUnsettled = 800, not 200.
        val bills = listOf(
            bill(
                id = 1, eventId = 10, payerId = 1, amount = 60000,
                shares = mapOf(1L to 30000L, 2L to 30000L)
            ),
            bill(
                id = 2, eventId = 20, payerId = 2, amount = 100000,
                shares = mapOf(1L to 50000L, 2L to 50000L)
            )
        )
        val result = HomeLedgerMath.aggregate(bills, emptyList())

        // Aggregated member balances net across events
        assertEquals(-20000L, result.balances[1L])
        assertEquals(20000L, result.balances[2L])
        // Total unsettled keeps event-level positive credits separate
        assertEquals(80000L, result.totalUnsettled)
    }

    @Test
    fun eventSpendsExcludeRepayments() {
        val bills = listOf(
            bill(
                id = 1, eventId = 10, payerId = 1, amount = 50000,
                shares = mapOf(1L to 25000L, 2L to 25000L)
            )
        )
        val payments = listOf(
            PaymentEntity(
                id = 1, eventId = 10,
                fromMemberId = 2, toMemberId = 1,
                amountPaise = 25000
            )
        )
        val result = HomeLedgerMath.aggregate(bills, payments)

        assertEquals(50000L, result.eventSpends[10L])
    }

    @Test
    fun overpaymentFlipsBalances() {
        val bills = listOf(
            bill(
                id = 1, eventId = 10, payerId = 1, amount = 10000,
                shares = mapOf(1L to 5000L, 2L to 5000L)
            )
        )
        val payments = listOf(
            PaymentEntity(
                id = 1, eventId = 10,
                fromMemberId = 2, toMemberId = 1,
                amountPaise = 10000
            )
        )
        val result = HomeLedgerMath.aggregate(bills, payments)

        // Member 2 overpaid 5000 — now member 1 owes them
        assertEquals(-5000L, result.balances[1L])
        assertEquals(5000L, result.balances[2L])
        assertEquals(5000L, result.totalUnsettled)
    }
}