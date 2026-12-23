package com.billbase

object RepaymentMath {

    /**
     * Applies one direct repayment to one event's balances.
     *
     * Negative balance = has to pay.
     * Positive balance = will receive.
     *
     * This returns a new map without changing the original.
     */
    fun applyRepayment(
        balances: Map<Long, Long>,
        fromMemberId: Long,
        toMemberId: Long,
        amountPaise: Long
    ): Map<Long, Long> {
        require(fromMemberId > 0L && toMemberId > 0L) {
            "Select valid members."
        }

        require(fromMemberId != toMemberId) {
            "Payer and recipient must be different members."
        }

        require(
            amountPaise in 1..ExpenseMath.MAX_AMOUNT_PAISE
        ) {
            "Enter a valid positive repayment amount."
        }

        require(
            fromMemberId in balances &&
                    toMemberId in balances
        ) {
            "Both members must belong to this event."
        }

        require(totalBalance(balances) == 0L) {
            "Event balances must add up to zero."
        }

        val updated = balances.toMutableMap()

        // A person paying back money moves their debt toward zero.
        updated[fromMemberId] = Math.addExact(
            updated.getValue(fromMemberId),
            amountPaise
        )

        // Receiving money reduces the amount still owed to them.
        updated[toMemberId] = Math.subtractExact(
            updated.getValue(toMemberId),
            amountPaise
        )

        check(totalBalance(updated) == 0L)

        return updated.toMap()
    }

    /**
     * Outstanding amount for one event.
     *
     * Counts positive balances once rather than adding both
     * debts and credits, which would double-count the amount.
     */
    fun outstandingPaise(
        balances: Map<Long, Long>
    ): Long {
        require(totalBalance(balances) == 0L) {
            "Event balances must add up to zero."
        }

        return balances.values
            .filter { it > 0L }
            .fold(0L) { total, value ->
                Math.addExact(total, value)
            }
    }

    private fun totalBalance(
        balances: Map<Long, Long>
    ): Long {
        return balances.values.fold(0L) { total, value ->
            Math.addExact(total, value)
        }
    }
}