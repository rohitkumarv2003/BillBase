package com.billbase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettlementMathTest {

    @Test
    fun emptyBalancesProduceNoSettlements() {
        assertEquals(emptyList<Settlement>(), SettlementMath.suggest(emptyMap()))
    }

    @Test
    fun allZeroBalancesProduceNoSettlements() {
        val balances = mapOf(1L to 0L, 2L to 0L, 3L to 0L)
        assertEquals(emptyList<Settlement>(), SettlementMath.suggest(balances))
    }

    @Test
    fun singleDebtorSingleCreditor() {
        val balances = mapOf(1L to 5000L, 2L to -5000L)
        val result = SettlementMath.suggest(balances)

        assertEquals(1, result.size)
        assertEquals(2L, result[0].from)
        assertEquals(1L, result[0].to)
        assertEquals(5000L, result[0].amountPaise)
    }

    @Test
    fun classicThreeWaySplit() {
        // Rohit paid ₹900 for 3 → 600 credit, two debtors of 300 each.
        val balances = mapOf(1L to 60000L, 2L to -30000L, 3L to -30000L)
        val result = SettlementMath.suggest(balances)

        assertEquals(2, result.size)
        // Deterministic order: debtor 2 first, then 3; both pay creditor 1.
        assertEquals(2L, result[0].from)
        assertEquals(1L, result[0].to)
        assertEquals(30000L, result[0].amountPaise)
        assertEquals(3L, result[1].from)
        assertEquals(1L, result[1].to)
        assertEquals(30000L, result[1].amountPaise)
    }

    @Test
    fun oneDebtorPaysTwoCreditors() {
        val balances = mapOf(1L to 20000L, 2L to 30000L, 3L to -50000L)
        val result = SettlementMath.suggest(balances)

        assertEquals(2, result.size)
        assertEquals(3L, result[0].from)
        assertEquals(1L, result[0].to)
        assertEquals(20000L, result[0].amountPaise)
        assertEquals(3L, result[1].from)
        assertEquals(2L, result[1].to)
        assertEquals(30000L, result[1].amountPaise)
    }

    @Test
    fun settlementAmountsAlwaysSumToOutstandingTotal() {
        val balances = mapOf(
            1L to 75000L,
            2L to 25000L,
            3L to -40000L,
            4L to -60000L
        )
        val result = SettlementMath.suggest(balances)
        val total = result.fold(0L) { sum, s -> sum + s.amountPaise }
        val expected = balances.values.filter { it > 0L }.sum()

        assertEquals(expected, total)
    }

    @Test
    fun applyingSuggestedSettlementsZeroesAllBalances() {
        val balances = mapOf(
            1L to 75000L,
            2L to 25000L,
            3L to -40000L,
            4L to -60000L
        )
        val result = SettlementMath.suggest(balances)

        val updated = balances.toMutableMap()
        result.forEach { s ->
            updated[s.from] = updated.getValue(s.from) + s.amountPaise
            updated[s.to] = updated.getValue(s.to) - s.amountPaise
        }

        assertTrue(updated.values.all { it == 0L })
    }

    @Test
    fun deterministicOrderByMemberId() {
        // Same balances as threeWaySplit but with different map iteration
        // order — result should still pair lowest debtor ID first.
        val balances = linkedMapOf(3L to -30000L, 1L to 60000L, 2L to -30000L)
        val result = SettlementMath.suggest(balances)

        assertEquals(2L, result[0].from)
        assertEquals(3L, result[1].from)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnbalancedMap() {
        SettlementMath.suggest(mapOf(1L to 100L, 2L to -50L))
    }
}