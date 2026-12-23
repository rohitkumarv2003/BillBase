package com.billbase

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class EventExpenseLedger(
    val bills: List<BillWithShares> = emptyList(),
    val totalSpendPaise: Long = 0L,
    val balances: Map<Long, Long> = emptyMap()
)

class ExpenseRepository(
    private val database: BillBaseDatabase
) {
    fun observeEvent(eventId: Long): Flow<EventExpenseLedger> {
        return database.billDao()
            .observeEventBills(eventId)
            .map { records ->
                var total = 0L
                val balances = mutableMapOf<Long, Long>()

                fun adjust(id: Long, change: Long) {
                    balances[id] = Math.addExact(balances[id] ?: 0L, change)
                }

                records.forEach { record ->
                    val bill = record.bill
                    val shareTotal = record.shares.fold(0L) { sum, share ->
                        require(share.amountPaise >= 0L)
                        Math.addExact(sum, share.amountPaise)
                    }
                    check(record.shares.isNotEmpty())
                    check(shareTotal == bill.amountPaise)

                    total = Math.addExact(total, bill.amountPaise)
                    adjust(bill.payerId, bill.amountPaise)
                    record.shares.forEach { adjust(it.memberId, -it.amountPaise) }
                }

                check(balances.values.fold(0L, Math::addExact) == 0L)

                EventExpenseLedger(
                    bills = records,
                    totalSpendPaise = total,
                    balances = balances.toMap()
                )
            }
    }

    suspend fun addExpense(bill: BillEntity, selectedMemberIds: Set<Long>): Long {
        return database.withTransaction {
            val event = database.eventDao().findEvent(bill.eventId)
            require(event != null) { "This event is no longer available." }
            database.billDao().addExpense(bill, selectedMemberIds)
        }
    }

    suspend fun updateExpense(bill: BillEntity, selectedMemberIds: Set<Long>) {
        database.withTransaction {
            val event = database.eventDao().findEvent(bill.eventId)
            require(event != null) { "This event is no longer available." }
            database.billDao().updateExpense(bill, selectedMemberIds)
        }
    }

    suspend fun deleteExpense(id: Long) {
        database.withTransaction {
            database.billDao().deleteExpense(id)
        }
    }
}