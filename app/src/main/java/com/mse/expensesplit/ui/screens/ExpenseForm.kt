package com.mse.expensesplit.ui.screens

import com.mse.expensesplit.data.Expense
import com.mse.expensesplit.data.Member
import java.util.UUID

/** Raw, unvalidated values of the Add Expense form. */
data class ExpenseFormInput(
    val title: String = "",
    val amount: String = "",
    val payerId: String? = null,
    val participantIds: Set<String> = emptySet()
)

/** Per-field error messages; null means the field is valid. */
data class ExpenseFormErrors(
    val title: String? = null,
    val amount: String? = null,
    val payer: String? = null,
    val participants: String? = null,
    val memberName: String? = null
) {
    fun hasExpenseErrors(): Boolean =
        title != null || amount != null || payer != null || participants != null

    fun hasAnyErrors(): Boolean = hasExpenseErrors() || memberName != null
}

/** Outcome of validating an expense: either field errors or a ready-to-save expense. */
sealed interface ExpenseValidationResult {
    data class Invalid(val errors: ExpenseFormErrors) : ExpenseValidationResult
    data class Valid(val expense: Expense) : ExpenseValidationResult
}

/** Pure form rules, independent of Compose and the store so they can be unit tested. */
object ExpenseForm {

    const val PayerPlaceholder = "Select a payer"

    const val TitleRequired = "Enter an expense title."
    const val AmountRequired = "Enter a whole amount greater than zero."
    const val AmountTooLarge = "Amount is too large."
    const val PayerRequired = "Select who paid."
    const val ParticipantsRequired = "Select at least one participant."
    const val MemberNameRequired = "Enter a name to add a member."
    const val MemberNameDuplicate = "This member is already in the group."

    fun validateMemberName(name: String, members: List<Member>): String? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return MemberNameRequired
        if (members.any { it.name.trim().equals(trimmed, ignoreCase = true) }) {
            return MemberNameDuplicate
        }
        return null
    }

    /**
     * Validates the expense fields against the current group. [existingTotal] is
     * the sum of already saved expenses so the receipt total cannot overflow Long.
     */
    fun validateExpense(
        input: ExpenseFormInput,
        members: List<Member>,
        existingTotal: Long = 0L
    ): ExpenseValidationResult {
        val memberIds = members.map { it.id }.toSet()
        val errors = ExpenseFormErrors(
            title = if (input.title.isBlank()) TitleRequired else null,
            amount = validateAmount(input.amount, existingTotal),
            payer = if (input.payerId != null && input.payerId in memberIds) null else PayerRequired,
            participants = if (input.participantIds.isNotEmpty() &&
                input.participantIds.all { it in memberIds }
            ) {
                null
            } else {
                ParticipantsRequired
            }
        )

        if (errors.hasExpenseErrors()) return ExpenseValidationResult.Invalid(errors)

        return ExpenseValidationResult.Valid(
            Expense(
                id = UUID.randomUUID().toString(),
                title = input.title.trim(),
                amount = requireNotNull(input.amount.trim().toLongOrNull()),
                paidById = requireNotNull(input.payerId),
                participantIds = members.filter { it.id in input.participantIds }.map { it.id }
            )
        )
    }

    private fun validateAmount(raw: String, existingTotal: Long): String? {
        val amount = raw.trim().toLongOrNull() ?: return AmountRequired
        if (amount <= 0L) return AmountRequired
        if (existingTotal > 0L && amount > Long.MAX_VALUE - existingTotal) return AmountTooLarge
        return null
    }
}
