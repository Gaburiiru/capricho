package com.example.caprichoapp.data.mapper

import com.example.caprichoapp.data.remote.dto.GoalContributionDto
import com.example.caprichoapp.data.remote.dto.GroupMemberDto
import com.example.caprichoapp.data.remote.dto.InvitePreviewDto
import com.example.caprichoapp.data.remote.dto.SharedExpenseDto
import com.example.caprichoapp.data.remote.dto.SharedGoalDto
import com.example.caprichoapp.data.remote.dto.SharedGroupDto
import com.example.caprichoapp.domain.model.GoalContribution
import com.example.caprichoapp.domain.model.GroupMember
import com.example.caprichoapp.domain.model.InvitePreview
import com.example.caprichoapp.domain.model.SharedExpense
import com.example.caprichoapp.domain.model.SharedGoal
import com.example.caprichoapp.domain.model.SharedGroup
import kotlinx.datetime.LocalDate
import kotlin.math.roundToLong

/** Pesos (numeric(14,2) de Postgres) → centavos, sin errores de redondeo de Double. */
internal fun Double.toCents(): Long = (this * 100).roundToLong()

internal fun Long.centsToAmount(): Double = this / 100.0

private val FallbackDate = LocalDate(2024, 1, 1)

/** Gastos del más nuevo al más viejo; metas en el orden en que se crearon. */
fun SharedGroupDto.toDomain(): SharedGroup = SharedGroup(
    id = id,
    name = name,
    inviteCode = inviteCode,
    members = members.map { it.toDomain() },
    expenses = expenses
        .filter { it.archivedAt == null }
        .sortedWith(compareByDescending<SharedExpenseDto> { it.spentAt.orEmpty() }.thenByDescending { it.createdAt.orEmpty() })
        .map { it.toDomain() },
    archivedExpenses = expenses.filter { it.archivedAt != null }.map { it.toDomain() },
    goals = goals.sortedBy { it.createdAt.orEmpty() }.map { it.toDomain() },
    createdBy = createdBy,
)

fun GroupMemberDto.toDomain(): GroupMember = GroupMember(
    userId = userId,
    name = displayName,
    isActive = leftAt == null,
    sharePercent = sharePercent,
)

fun SharedExpenseDto.toDomain(): SharedExpense = SharedExpense(
    id = id,
    paidBy = paidBy,
    title = title,
    amountCents = amount.toCents(),
    splitAmong = splitAmong,
    isSettlement = isSettlement,
    spentAt = spentAt?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: FallbackDate,
)

fun SharedGoalDto.toDomain(): SharedGoal = SharedGoal(
    id = id,
    title = title,
    targetCents = targetAmount.toCents(),
    createdBy = createdBy,
    contributions = contributions.map { it.toDomain() },
)

fun GoalContributionDto.toDomain(): GoalContribution = GoalContribution(
    id = id,
    userId = userId,
    amountCents = amount.toCents(),
)

fun InvitePreviewDto.toDomain(): InvitePreview = InvitePreview(
    groupId = groupId,
    name = name,
    memberCount = memberCount,
    alreadyMember = alreadyMember,
)
