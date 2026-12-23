package com.billbase

/**
 * Pure aggregation for Home's figures. Kept separate from
 * RepaymentRepository so it can be unit-tested without Room.
 */
object HomeLedgerMath {

    data class Result(
        val balances: Map<Long, Long>,
        val eventSpends: Map<Long, Long>,
        val totalUnsettled: Long
    )

    fun aggregate(
        bills: List<BillWithShares>,
        payments: List<PaymentEntity>
    ): Result {
        val eventBalances = mutableMapOf<Long, MutableMap<Long, Long>>()
        val eventSpends = mutableMapOf<Long, Long>()

        fun adjustIn(map: MutableMap<Long, Long>, id: Long, amount: Long) {
            map[id] = Math.addExact(map[id] ?: 0L, amount)
        }

        bills.forEach { record ->
            val bill = record.bill
            val map = eventBalances.getOrPut(bill.eventId) { mutableMapOf() }
            adjustIn(map, bill.payerId, bill.amountPaise)
            record.shares.forEach { adjustIn(map, it.memberId, -it.amountPaise) }
            eventSpends[bill.eventId] = Math.addExact(
                eventSpends[bill.eventId] ?: 0L,
                bill.amountPaise
            )
        }

        payments.forEach { p ->
            val map = eventBalances.getOrPut(p.eventId) { mutableMapOf() }
            adjustIn(map, p.fromMemberId, p.amountPaise)
            adjustIn(map, p.toMemberId, -p.amountPaise)
        }

        val aggregate = mutableMapOf<Long, Long>()
        var totalUnsettled = 0L

        eventBalances.values.forEach { map ->
            check(map.values.fold(0L, Math::addExact) == 0L)
            map.forEach { (id, balance) ->
                aggregate[id] = Math.addExact(aggregate[id] ?: 0L, balance)
                if (balance > 0L) {
                    totalUnsettled = Math.addExact(totalUnsettled, balance)
                }
            }
        }

        return Result(
            balances = aggregate.toMap(),
            eventSpends = eventSpends.toMap(),
            totalUnsettled = totalUnsettled
        )
    }
}