package com.billbase

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

object ExpenseMath {

    // Maximum amount allowed for a single expense:
    // ₹1,00,00,000.00
    const val MAX_AMOUNT_PAISE = 1_000_000_000L

    /**
     * Converts user input such as "100.50" into 10050 paise.
     *
     * Returns null for invalid input.
     * Currency symbols and commas are not accepted.
     */
    fun parseAmount(input: String): Long? {
        val clean = input.trim()

        if (!Regex("""[0-9]+(\.[0-9]{1,2})?""").matches(clean)) {
            return null
        }

        return try {
            val paise = BigDecimal(clean)
                .movePointRight(2)
                .longValueExact()

            paise.takeIf {
                it in 1..MAX_AMOUNT_PAISE
            }
        } catch (exception: ArithmeticException) {
            null
        } catch (exception: NumberFormatException) {
            null
        }
    }

    /**
     * Splits an amount equally among unique participants.
     *
     * Leftover paise go to the lowest member IDs first.
     */
    fun split(
        amountPaise: Long,
        participantIds: Collection<Long>
    ): Map<Long, Long> {
        require(amountPaise in 1..MAX_AMOUNT_PAISE) {
            "Enter a valid positive amount."
        }

        val ids = participantIds.distinct().sorted()

        require(ids.isNotEmpty()) {
            "Select at least one participant."
        }

        require(ids.all { it > 0L }) {
            "Participant IDs must be valid."
        }

        val baseShare = amountPaise / ids.size
        val remainder = amountPaise % ids.size

        return ids.mapIndexed { index, memberId ->
            val extraPaise = if (index.toLong() < remainder) {
                1L
            } else {
                0L
            }

            memberId to (baseShare + extraPaise)
        }.toMap()
    }

    /**
     * Calculates the balance effect of one expense.
     *
     * Positive = will receive.
     * Negative = has to pay.
     *
     * The payer has their own share deducted only if
     * they are included among the participants.
     */
    fun expenseBalances(
        payerId: Long,
        amountPaise: Long,
        participantIds: Collection<Long>
    ): Map<Long, Long> {
        require(payerId > 0L) {
            "Select a valid payer."
        }

        val shares = split(amountPaise, participantIds)

        val balances = shares
            .mapValues { (_, share) -> -share }
            .toMutableMap()

        balances[payerId] =
            (balances[payerId] ?: 0L) + amountPaise

        return balances.toMap()
    }

    fun formatAmount(amountPaise: Long): String {
        val formatter = NumberFormat.getCurrencyInstance(
            Locale("en", "IN")
        )

        formatter.minimumFractionDigits =
            if (amountPaise % 100L == 0L) 0 else 2

        formatter.maximumFractionDigits = 2

        return formatter.format(
            BigDecimal.valueOf(amountPaise, 2)
        )
    }
}