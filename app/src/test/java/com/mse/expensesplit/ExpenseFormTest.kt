package com.mse.expensesplit

import com.mse.expensesplit.data.Member
import com.mse.expensesplit.ui.screens.ExpenseForm
import com.mse.expensesplit.ui.screens.ExpenseFormInput
import com.mse.expensesplit.ui.screens.ExpenseValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpenseFormTest {

    private val sara = Member(id = "1", name = "Sara")
    private val ali = Member(id = "2", name = "Ali")
    private val nima = Member(id = "3", name = "Nima")
    private val members = listOf(sara, ali, nima)

    private fun validInput() = ExpenseFormInput(
        title = "  Taxi  ",
        amount = "90000",
        payerId = sara.id,
        participantIds = setOf(sara.id, ali.id, nima.id)
    )

    @Test
    fun validExpenseIsTrimmedAndKeepsGroupParticipantOrder() {
        val result = ExpenseForm.validateExpense(validInput(), members, existingTotal = 1000L)
        assertTrue(result is ExpenseValidationResult.Valid)
        val expense = (result as ExpenseValidationResult.Valid).expense
        assertEquals("Taxi", expense.title)
        assertEquals(90000L, expense.amount)
        assertEquals(sara.id, expense.paidById)
        assertEquals(listOf("1", "2", "3"), expense.participantIds)
    }

    @Test
    fun emptyFormShowsAllFourExpenseErrors() {
        val result = ExpenseForm.validateExpense(ExpenseFormInput(), members)
        assertTrue(result is ExpenseValidationResult.Invalid)
        val errors = (result as ExpenseValidationResult.Invalid).errors
        assertEquals(ExpenseForm.TitleRequired, errors.title)
        assertEquals(ExpenseForm.AmountRequired, errors.amount)
        assertEquals(ExpenseForm.PayerRequired, errors.payer)
        assertEquals(ExpenseForm.ParticipantsRequired, errors.participants)
    }

    @Test
    fun blankTitleIsRejected() {
        val result = ExpenseForm.validateExpense(validInput().copy(title = "   "), members)
        assertEquals(
            ExpenseForm.TitleRequired,
            (result as ExpenseValidationResult.Invalid).errors.title
        )
    }

    @Test
    fun invalidAmountsAreRejected() {
        for (raw in listOf("", "0", "-5", "abc", "12.5", "99999999999999999999")) {
            val result = ExpenseForm.validateExpense(validInput().copy(amount = raw), members)
            assertEquals(
                "Amount '$raw'",
                ExpenseForm.AmountRequired,
                (result as ExpenseValidationResult.Invalid).errors.amount
            )
        }
    }

    @Test
    fun amountThatOverflowsGroupTotalIsRejected() {
        val result = ExpenseForm.validateExpense(
            validInput().copy(amount = "100"),
            members,
            existingTotal = Long.MAX_VALUE - 10
        )
        assertEquals(
            ExpenseForm.AmountTooLarge,
            (result as ExpenseValidationResult.Invalid).errors.amount
        )
    }

    @Test
    fun payerAndParticipantsMustBelongToTheGroup() {
        val result = ExpenseForm.validateExpense(
            validInput().copy(payerId = "stranger", participantIds = setOf(sara.id, "stranger")),
            members
        )
        val errors = (result as ExpenseValidationResult.Invalid).errors
        assertEquals(ExpenseForm.PayerRequired, errors.payer)
        assertEquals(ExpenseForm.ParticipantsRequired, errors.participants)

        val noParticipants = ExpenseForm.validateExpense(
            validInput().copy(participantIds = emptySet()),
            members
        )
        assertEquals(
            ExpenseForm.ParticipantsRequired,
            (noParticipants as ExpenseValidationResult.Invalid).errors.participants
        )
    }

    @Test
    fun memberNameRejectsBlankAndDuplicateNames() {
        assertEquals(ExpenseForm.MemberNameRequired, ExpenseForm.validateMemberName("  ", members))
        assertEquals(ExpenseForm.MemberNameDuplicate, ExpenseForm.validateMemberName("sara", members))
        assertNull(ExpenseForm.validateMemberName("  Omid  ", members))
        assertEquals(ExpenseForm.MemberNameDuplicate, ExpenseForm.validateMemberName(" Sara ", members))
    }
}
