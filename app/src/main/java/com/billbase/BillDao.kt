package com.billbase

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class BillWithShares(
    @Embedded
    val bill: BillEntity,

    @Relation(
        parentColumn = "id",
        entityColumn = "billId"
    )
    val shares: List<BillShareEntity>
)

@Dao
abstract class BillDao {

    @Transaction
    @Query(
        """
        SELECT * FROM bills
        WHERE eventId = :eventId
        ORDER BY date DESC, id DESC
        """
    )
    abstract fun observeEventBills(eventId: Long): Flow<List<BillWithShares>>

    @Transaction
    @Query(
        """
        SELECT * FROM bills
        ORDER BY date DESC, id DESC
        """
    )
    abstract fun observeAllBills(): Flow<List<BillWithShares>>

    @Transaction
    @Query("SELECT * FROM bills WHERE id = :id")
    abstract suspend fun findBillWithShares(id: Long): BillWithShares?

    @Query(
        """
        SELECT members.id
        FROM members
        INNER JOIN event_members
            ON members.id = event_members.memberId
        WHERE event_members.eventId = :eventId
          AND event_members.active = 1
          AND members.archived = 0
        ORDER BY members.id
        """
    )
    protected abstract suspend fun activeMemberIds(eventId: Long): List<Long>

    @Insert
    protected abstract suspend fun insertBill(bill: BillEntity): Long

    @Insert
    protected abstract suspend fun insertShares(shares: List<BillShareEntity>)

    @Query("DELETE FROM bill_shares WHERE billId = :billId")
    protected abstract suspend fun deleteShares(billId: Long)

    @Query("UPDATE bills SET payerId = :payerId, amountPaise = :amountPaise, name = :name, description = :description, date = :date, splitWithAll = :splitWithAll WHERE id = :id")
    protected abstract suspend fun updateBillRow(
        id: Long,
        payerId: Long,
        amountPaise: Long,
        name: String,
        description: String,
        date: Long,
        splitWithAll: Boolean
    )

    @Query("DELETE FROM bills WHERE id = :id")
    protected abstract suspend fun deleteBillRow(id: Long)

    @Transaction
    open suspend fun addExpense(
        bill: BillEntity,
        selectedMemberIds: Set<Long>
    ): Long {
        require(bill.id == 0L) { "Use this operation only for a new expense." }
        validateCommon(bill)
        val activeIds = activeMemberIds(bill.eventId).toSet()
        val participants = resolveParticipants(bill, selectedMemberIds, activeIds)
        val shares = ExpenseMath.split(bill.amountPaise, participants)

        val billId = insertBill(
            bill.copy(
                name = bill.name.trim(),
                description = bill.description.trim()
            )
        )
        insertShares(
            shares.map { (memberId, amount) ->
                BillShareEntity(billId, memberId, amount)
            }
        )
        return billId
    }

    @Transaction
    open suspend fun updateExpense(
        bill: BillEntity,
        selectedMemberIds: Set<Long>
    ) {
        require(bill.id != 0L) { "Missing bill id." }
        require(findBillWithShares(bill.id) != null) { "This expense no longer exists." }
        validateCommon(bill)

        // Preserve the original participant snapshot when splitWithAll=true
        // and the bill already existed as "split with all".
        val activeIds = activeMemberIds(bill.eventId).toSet()
        val participants = if (bill.splitWithAll) {
            val existing = findBillWithShares(bill.id)
            existing?.shares?.map { it.memberId }?.toSet()
                ?.takeIf { it.isNotEmpty() } ?: activeIds
        } else {
            selectedMemberIds
        }

        require(participants.isNotEmpty()) { "Select at least one participant." }
        require(participants.all { it in activeIds || it in (findBillWithShares(bill.id)?.shares?.map { s -> s.memberId }?.toSet() ?: emptySet()) }) {
            "All participants must belong to this event."
        }

        updateBillRow(
            id = bill.id,
            payerId = bill.payerId,
            amountPaise = bill.amountPaise,
            name = bill.name.trim(),
            description = bill.description.trim(),
            date = bill.date,
            splitWithAll = bill.splitWithAll
        )
        deleteShares(bill.id)
        val shares = ExpenseMath.split(bill.amountPaise, participants)
        insertShares(
            shares.map { (memberId, amount) ->
                BillShareEntity(bill.id, memberId, amount)
            }
        )
    }

    @Transaction
    open suspend fun deleteExpense(id: Long) {
        deleteBillRow(id)
    }

    private suspend fun validateCommon(bill: BillEntity) {
        require(bill.eventId > 0L) { "Select a valid event." }
        require(bill.payerId > 0L) { "Select a valid payer." }
        require(bill.amountPaise in 1..ExpenseMath.MAX_AMOUNT_PAISE) {
            "Enter a valid positive amount."
        }
        require(bill.name.trim().length <= 100) {
            "Please keep the name under 100 characters."
        }
        require(bill.description.trim().length <= 1000) {
            "Please keep the description under 1,000 characters."
        }
        val activeIds = activeMemberIds(bill.eventId).toSet()
        require(bill.payerId in activeIds) {
            "Select a payer who belongs to this event."
        }
    }

    private fun resolveParticipants(
        bill: BillEntity,
        selected: Set<Long>,
        activeIds: Set<Long>
    ): Set<Long> {
        val participants = if (bill.splitWithAll) activeIds else selected
        require(participants.isNotEmpty()) { "Select at least one participant." }
        require(participants.all { it in activeIds }) {
            "All participants must belong to this event."
        }
        return participants
    }

    @Query("DELETE FROM bills")
    protected abstract suspend fun deleteAllBillsRow()

    @Transaction
    open suspend fun deleteAllBills() {
        deleteAllBillsRow()
    }
}