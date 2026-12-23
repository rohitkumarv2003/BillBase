package com.billbase

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class PaymentDao {

    @Query(
        """
        SELECT * FROM payments
        WHERE eventId = :eventId
        ORDER BY date DESC, id DESC
        """
    )
    abstract fun observeEventPayments(eventId: Long): Flow<List<PaymentEntity>>

    @Query(
        """
        SELECT * FROM payments
        ORDER BY date DESC, id DESC
        """
    )
    abstract fun observeAllPayments(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE id = :id")
    abstract suspend fun findPayment(id: Long): PaymentEntity?

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM event_members
            INNER JOIN members
                ON members.id = event_members.memberId
            WHERE event_members.eventId = :eventId
              AND event_members.memberId = :memberId
              AND event_members.active = 1
              AND members.archived = 0
        )
        """
    )
    protected abstract suspend fun isActiveEventMember(
        eventId: Long,
        memberId: Long
    ): Boolean

    @Insert
    protected abstract suspend fun insertPayment(payment: PaymentEntity): Long

    @Update
    protected abstract suspend fun updatePayment(payment: PaymentEntity)

    @Query("DELETE FROM payments WHERE id = :id")
    protected abstract suspend fun deletePaymentRow(id: Long)

    @Transaction
    open suspend fun addRepayment(payment: PaymentEntity): Long {
        validate(payment, requireNew = true)
        return insertPayment(
            payment.copy(
                name = payment.name.trim(),
                description = payment.description.trim()
            )
        )
    }

    @Transaction
    open suspend fun updateRepayment(payment: PaymentEntity) {
        require(payment.id != 0L) { "Missing repayment id." }
        require(findPayment(payment.id) != null) { "This repayment no longer exists." }
        validate(payment, requireNew = false)
        updatePayment(
            payment.copy(
                name = payment.name.trim(),
                description = payment.description.trim()
            )
        )
    }

    @Transaction
    open suspend fun deleteRepayment(id: Long) {
        deletePaymentRow(id)
    }

    private suspend fun validate(payment: PaymentEntity, requireNew: Boolean) {
        if (requireNew) {
            require(payment.id == 0L) { "Use this operation only for a new repayment." }
        }
        require(payment.eventId > 0L) { "Select a valid event." }
        require(payment.fromMemberId > 0L && payment.toMemberId > 0L) {
            "Select valid members."
        }
        require(payment.fromMemberId != payment.toMemberId) {
            "Payer and recipient must be different members."
        }
        require(payment.amountPaise in 1..ExpenseMath.MAX_AMOUNT_PAISE) {
            "Enter a valid positive repayment amount."
        }
        require(payment.name.trim().length <= 100) {
            "Please keep the name under 100 characters."
        }
        require(payment.description.trim().length <= 1000) {
            "Please keep the description under 1,000 characters."
        }
        require(isActiveEventMember(payment.eventId, payment.fromMemberId)) {
            "The payer must be an active member of this event."
        }
        require(isActiveEventMember(payment.eventId, payment.toMemberId)) {
            "The recipient must be an active member of this event."
        }
    }

    @Query("DELETE FROM payments")
    abstract suspend fun deleteAll()
}