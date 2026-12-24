package com.mse.expensesplit.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.mse.expensesplit.data.Expense
import com.mse.expensesplit.data.Group
import com.mse.expensesplit.data.GroupStore
import com.mse.expensesplit.data.Member
import com.mse.expensesplit.data.SettlementCalculator
import com.mse.expensesplit.data.Transfer
import com.mse.expensesplit.ui.components.NumberInput
import com.mse.expensesplit.ui.components.PrimaryButton
import com.mse.expensesplit.ui.components.SecondaryButton
import com.mse.expensesplit.ui.components.SelectInput
import com.mse.expensesplit.ui.components.TextInput
import com.mse.expensesplit.ui.theme.Dimens
import com.mse.expensesplit.ui.theme.ExpenseSplitTheme
import java.util.Locale

private enum class GroupView { RECEIPT, ADD_EXPENSE }

private fun formatTomans(amount: Long): String =
    String.format(Locale.US, "%,d tomans", amount)

/**
 * One open group: its Receipt view (saved expenses, total, and who pays whom)
 * and the Add Expense form with member entry, validation, and saving.
 * Opened by tapping a group row on the Home list.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupScreen(
    groupId: String,
    onBack: () -> Unit = {}
) {
    val group = GroupStore.groupById(groupId)

    var view by rememberSaveable(groupId) { mutableStateOf(GroupView.RECEIPT) }
    var title by rememberSaveable(groupId) { mutableStateOf("") }
    var amount by rememberSaveable(groupId) { mutableStateOf("") }
    var payerId by rememberSaveable(groupId) { mutableStateOf<String?>(null) }
    var participantIds by rememberSaveable(
        groupId,
        stateSaver = listSaver<Set<String>, String>(
            save = { it.toList() },
            restore = { it.toSet() }
        )
    ) { mutableStateOf(emptySet()) }
    var memberName by rememberSaveable(groupId) { mutableStateOf("") }
    var titleError by rememberSaveable(groupId) { mutableStateOf<String?>(null) }
    var amountError by rememberSaveable(groupId) { mutableStateOf<String?>(null) }
    var payerError by rememberSaveable(groupId) { mutableStateOf<String?>(null) }
    var participantsError by rememberSaveable(groupId) { mutableStateOf<String?>(null) }
    var memberNameError by rememberSaveable(groupId) { mutableStateOf<String?>(null) }

    BackHandler(enabled = group != null && view == GroupView.ADD_EXPENSE) {
        view = GroupView.RECEIPT
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when {
                            group == null -> "Group"
                            view == GroupView.ADD_EXPENSE -> "Add expense"
                            else -> "Receipt"
                        },
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (group != null && view == GroupView.ADD_EXPENSE) {
                                view = GroupView.RECEIPT
                            } else {
                                onBack()
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { padding ->
        if (group == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(Dimens.ScreenPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Group not found", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            val errors = ExpenseFormErrors(
                title = titleError,
                amount = amountError,
                payer = payerError,
                participants = participantsError,
                memberName = memberNameError
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .padding(horizontal = Dimens.ScreenPadding)
            ) {
                when (view) {
                    GroupView.ADD_EXPENSE -> {
                        AddExpenseForm(
                            modifier = Modifier.weight(1f),
                            group = group,
                            title = title,
                            amount = amount,
                            payerId = payerId,
                            participantIds = participantIds,
                            memberName = memberName,
                            errors = errors,
                            onTitleChange = {
                                title = it
                                titleError = null
                            },
                            onAmountChange = {
                                amount = it
                                amountError = null
                            },
                            onPayerChange = {
                                payerId = it
                                payerError = null
                            },
                            onParticipantToggle = { id ->
                                participantIds = if (id in participantIds) {
                                    participantIds - id
                                } else {
                                    participantIds + id
                                }
                                participantsError = null
                            },
                            onMemberNameChange = {
                                memberName = it
                                memberNameError = null
                            },
                            onAddMember = {
                                memberNameError = ExpenseForm.validateMemberName(memberName, group.members)
                                if (memberNameError == null) {
                                    GroupStore.addMember(groupId, memberName.trim())
                                    memberName = ""
                                }
                            }
                        )
                        PrimaryButton(
                            text = "Save expense",
                            onClick = {
                                val existingTotal = group.expenses.sumOf { it.amount }
                                when (
                                    val result = ExpenseForm.validateExpense(
                                        ExpenseFormInput(title, amount, payerId, participantIds),
                                        group.members,
                                        existingTotal
                                    )
                                ) {
                                    is ExpenseValidationResult.Invalid -> {
                                        titleError = result.errors.title
                                        amountError = result.errors.amount
                                        payerError = result.errors.payer
                                        participantsError = result.errors.participants
                                    }
                                    is ExpenseValidationResult.Valid -> {
                                        GroupStore.addExpense(groupId, result.expense)
                                        title = ""
                                        amount = ""
                                        payerId = null
                                        participantIds = emptySet()
                                        memberName = ""
                                        titleError = null
                                        amountError = null
                                        payerError = null
                                        participantsError = null
                                        memberNameError = null
                                        view = GroupView.RECEIPT
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = Dimens.ScreenPadding)
                        )
                    }
                    GroupView.RECEIPT -> {
                        ReceiptView(
                            modifier = Modifier.weight(1f),
                            group = group
                        )
                        PrimaryButton(
                            text = "Add expense",
                            onClick = { view = GroupView.ADD_EXPENSE },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = Dimens.ScreenPadding)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Local theme override that gives the locked inputs the theme's small corner
 * radius and turns outline, label and arrow to Error for an invalid field.
 */
@Composable
private fun StyledField(
    hasError: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shapes = MaterialTheme.shapes
    MaterialTheme(
        colorScheme = if (hasError) {
            colors.copy(
                outline = colors.error,
                onSurfaceVariant = colors.error,
                primary = colors.error
            )
        } else {
            colors
        },
        shapes = shapes.copy(extraSmall = shapes.small),
        content = content
    )
}

@Composable
private fun FieldWithError(
    error: String?,
    indentError: Boolean = true,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)) {
        content()
        if (error != null) {
            Text(
                text = error,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = if (indentError) {
                    Modifier.padding(start = Dimens.spacingMd)
                } else {
                    Modifier
                }
            )
        }
    }
}

@Composable
private fun MemberCheckboxRow(
    name: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(Dimens.ButtonHeight)
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = onCheckedChange
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(name, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun AddExpenseForm(
    modifier: Modifier,
    group: Group,
    title: String,
    amount: String,
    payerId: String?,
    participantIds: Set<String>,
    memberName: String,
    errors: ExpenseFormErrors,
    onTitleChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onPayerChange: (String?) -> Unit,
    onParticipantToggle: (String) -> Unit,
    onMemberNameChange: (String) -> Unit,
    onAddMember: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(vertical = Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
    ) {
        Text(
            text = group.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        FieldWithError(error = errors.title) {
            StyledField(hasError = errors.title != null) {
                TextInput(
                    label = "Expense title",
                    value = title,
                    onValueChange = onTitleChange
                )
            }
        }

        FieldWithError(error = errors.amount) {
            StyledField(hasError = errors.amount != null) {
                NumberInput(
                    label = "Amount (tomans)",
                    value = amount,
                    onValueChange = onAmountChange
                )
            }
        }

        FieldWithError(error = errors.payer) {
            StyledField(hasError = errors.payer != null) {
                SelectInput(
                    label = "Payer",
                    options = group.members.map { it.name },
                    selectedOption = group.members.firstOrNull { it.id == payerId }?.name
                        ?: ExpenseForm.PayerPlaceholder,
                    onOptionSelected = { selectedName ->
                        onPayerChange(group.members.firstOrNull { it.name == selectedName }?.id)
                    }
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)) {
            Text("Split among", style = MaterialTheme.typography.titleMedium)
            Text(
                "Split equally among selected members.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)) {
                StyledField(hasError = errors.participants != null) {
                    Column {
                        group.members.forEach { member ->
                            MemberCheckboxRow(
                                name = member.name,
                                checked = member.id in participantIds,
                                onCheckedChange = { onParticipantToggle(member.id) }
                            )
                        }
                    }
                }
                if (errors.participants != null) {
                    Text(
                        text = errors.participants,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    StyledField(hasError = errors.memberName != null) {
                        TextInput(
                            label = "Member name",
                            value = memberName,
                            onValueChange = onMemberNameChange
                        )
                    }
                }
                SecondaryButton(
                    text = "Add member",
                    onClick = onAddMember,
                    // OutlinedTextField reserves label space above its outline;
                    // this keeps the button centred on the field.
                    modifier = Modifier.padding(top = Dimens.spacingSm)
                )
            }
            if (errors.memberName != null) {
                Text(
                    text = errors.memberName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = Dimens.spacingMd)
                )
            }
        }
    }
}

@Composable
private fun ReceiptView(
    modifier: Modifier,
    group: Group
) {
    val expenses = group.expenses
    val total = expenses.sumOf { it.amount }
    val transfers = SettlementCalculator.calculateTransfers(group.members, expenses)
    val nameById = group.members.associate { it.id to it.name }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(vertical = Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingLg)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = MaterialTheme.shapes.medium
        ) {
            Column(
                modifier = Modifier.padding(Dimens.spacingMd),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)
            ) {
                Text(group.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    "Total spent",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(formatTomans(total), style = MaterialTheme.typography.titleLarge)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)) {
            Text("Expenses", style = MaterialTheme.typography.titleMedium)
            if (expenses.isEmpty()) {
                Text(
                    "No expenses in this group yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.ListItemSpacing)) {
                    expenses.forEach { expense -> ExpenseCard(expense, nameById) }
                }
            }
        }

        if (expenses.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)) {
                Text("Who pays whom", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Payments that settle all balances.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (transfers.isEmpty()) {
                    Text(
                        "Everyone is settled up.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.ListItemSpacing)) {
                        transfers.forEach { transfer -> TransferCard(transfer, nameById) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseCard(
    expense: Expense,
    nameById: Map<String, String>
) {
    val payerName = nameById[expense.paidById] ?: "Unknown"
    val participantCount = expense.participantIds.size
    val participantLabel = if (participantCount == 1) "1 participant" else "$participantCount participants"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.RowHeight)
                .padding(
                    horizontal = Dimens.spacingSm + Dimens.spacingXs,
                    vertical = Dimens.spacingSm
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Paid by $payerName · $participantLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = formatTomans(expense.amount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TransferCard(
    transfer: Transfer,
    nameById: Map<String, String>
) {
    val fromName = nameById[transfer.fromId] ?: "Unknown"
    val toName = nameById[transfer.toId] ?: "Unknown"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.ButtonHeight - Dimens.spacingXs)
                .padding(
                    horizontal = Dimens.spacingSm + Dimens.spacingXs,
                    vertical = Dimens.spacingSm
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
        ) {
            Text(
                text = "$fromName pays $toName",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatTomans(transfer.amount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
        }
    }
}

private fun previewGroup(expenses: List<Expense> = emptyList()) = Group(
    id = "preview",
    name = "Northern trip",
    members = listOf(
        Member(id = "1", name = "Sara"),
        Member(id = "2", name = "Ali"),
        Member(id = "3", name = "Nima")
    ),
    expenses = expenses
)

@Preview(name = "Receipt empty", showBackground = true)
@Composable
private fun ReceiptEmptyPreview() {
    ExpenseSplitTheme {
        ReceiptView(modifier = Modifier, group = previewGroup())
    }
}

@Preview(name = "Receipt with taxi", showBackground = true)
@Composable
private fun ReceiptFilledPreview() {
    ExpenseSplitTheme {
        ReceiptView(
            modifier = Modifier,
            group = previewGroup(
                listOf(
                    Expense(
                        id = "e1",
                        title = "Taxi",
                        amount = 90_000L,
                        paidById = "1",
                        participantIds = listOf("1", "2", "3")
                    )
                )
            )
        )
    }
}
