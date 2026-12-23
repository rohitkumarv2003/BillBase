package com.billbase

sealed class TransactionRow {
    abstract val id: Long
    abstract val eventId: Long
    abstract val date: Long
    abstract val amountPaise: Long
    abstract val name: String
    abstract val description: String
    abstract val kind: String

    data class Bill(
        val bill: BillWithShares
    ) : TransactionRow() {
        override val id get() = bill.bill.id
        override val eventId get() = bill.bill.eventId
        override val date get() = bill.bill.date
        override val amountPaise get() = bill.bill.amountPaise
        override val name get() = bill.bill.name.ifBlank { "Expense" }
        override val description get() = bill.bill.description
        override val kind get() = "bill"
    }

    data class Payment(
        val payment: PaymentEntity
    ) : TransactionRow() {
        override val id get() = payment.id
        override val eventId get() = payment.eventId
        override val date get() = payment.date
        override val amountPaise get() = payment.amountPaise
        override val name get() = payment.name.ifBlank { "Repayment" }
        override val description get() = payment.description
        override val kind get() = "payment"
    }
}

fun EventLedger.asRows(): List<TransactionRow> {
    val rows = mutableListOf<TransactionRow>()
    bills.forEach { rows += TransactionRow.Bill(it) }
    payments.forEach { rows += TransactionRow.Payment(it) }
    return rows.sortedWith(
        compareByDescending<TransactionRow> { it.date }
            .thenByDescending { it.id }
            .thenBy { it.kind }
    )
}