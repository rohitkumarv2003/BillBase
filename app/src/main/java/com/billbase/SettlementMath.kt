package com.billbase

data class Settlement(
    val from: Long,
    val to: Long,
    val amountPaise: Long
)

object SettlementMath {
    /**
     * Deterministic pairing: debtors in ascending ID order pay creditors
     * in ascending ID order. Each step settles the smaller remaining
     * amount. Not guaranteed globally minimum-count; simple and auditable.
     */
    fun suggest(balances: Map<Long, Long>): List<Settlement> {
        require(balances.values.fold(0L, Math::addExact) == 0L) {
            "Balances must sum to zero."
        }

        val debtors = balances.entries
            .filter { it.value < 0L }
            .sortedBy { it.key }
            .map { it.key to -it.value }
            .toMutableList()

        val creditors = balances.entries
            .filter { it.value > 0L }
            .sortedBy { it.key }
            .map { it.key to it.value }
            .toMutableList()

        val result = mutableListOf<Settlement>()
        var d = 0
        var c = 0

        while (d < debtors.size && c < creditors.size) {
            val (debtorId, debtorAmt) = debtors[d]
            val (creditorId, creditorAmt) = creditors[c]
            val amount = minOf(debtorAmt, creditorAmt)

            result += Settlement(debtorId, creditorId, amount)

            debtors[d] = debtorId to (debtorAmt - amount)
            creditors[c] = creditorId to (creditorAmt - amount)

            if (debtors[d].second == 0L) d++
            if (creditors[c].second == 0L) c++
        }

        return result
    }
}