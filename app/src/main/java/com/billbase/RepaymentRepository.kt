package com.billbase

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class EventLedger(
    val bills: List<BillWithShares> = emptyList(),
    val payments: List<PaymentEntity> = emptyList(),
    val totalSpendPaise: Long = 0L,
    val balances: Map<Long, Long> = emptyMap(),
    val outstandingPaise: Long = 0L,
    val settlements: List<Settlement> = emptyList()
)

class RepaymentRepository(
    private val database: BillBaseDatabase
) {
    private val billDao = database.billDao()
    private val paymentDao = database.paymentDao()

    fun observeEvent(eventId: Long): Flow<EventLedger> {
        return combine(
            billDao.observeEventBills(eventId),
            paymentDao.observeEventPayments(eventId)
        ) { bills, payments -> buildLedger(bills, payments) }
    }

    fun observeAll(): Flow<HomeLedgerState> {
        return combine(
            billDao.observeAllBills(),
            paymentDao.observeAllPayments()
        ) { bills, payments -> buildHomeLedger(bills, payments) }
    }

    suspend fun addRepayment(payment: PaymentEntity): Long {
        return database.withTransaction { paymentDao.addRepayment(payment) }
    }

    suspend fun updateRepayment(payment: PaymentEntity) {
        database.withTransaction { paymentDao.updateRepayment(payment) }
    }

    suspend fun deleteRepayment(id: Long) {
        database.withTransaction { paymentDao.deleteRepayment(id) }
    }

    private fun buildLedger(
        bills: List<BillWithShares>,
        payments: List<PaymentEntity>
    ): EventLedger {
        var total = 0L
        val balances = mutableMapOf<Long, Long>()

        fun adjust(id: Long, change: Long) {
            balances[id] = Math.addExact(balances[id] ?: 0L, change)
        }

        bills.forEach { record ->
            val bill = record.bill
            total = Math.addExact(total, bill.amountPaise)
            adjust(bill.payerId, bill.amountPaise)
            record.shares.forEach { adjust(it.memberId, -it.amountPaise) }
        }

        payments.forEach { payment ->
            adjust(payment.fromMemberId, payment.amountPaise)
            adjust(payment.toMemberId, -payment.amountPaise)
        }

        check(balances.values.fold(0L, Math::addExact) == 0L)

        val balancesMap = balances.toMap()
        return EventLedger(
            bills = bills,
            payments = payments,
            totalSpendPaise = total,
            balances = balancesMap,
            outstandingPaise = balancesMap.values.filter { it > 0L }.fold(0L, Math::addExact),
            settlements = SettlementMath.suggest(balancesMap)
        )
    }

    private fun buildHomeLedger(
        bills: List<BillWithShares>,
        payments: List<PaymentEntity>
    ): HomeLedgerState {
        val result = HomeLedgerMath.aggregate(bills, payments)
        return HomeLedgerState(
            loading = false,
            balances = result.balances,
            eventSpends = result.eventSpends,
            totalUnsettled = result.totalUnsettled
        )
    }
}